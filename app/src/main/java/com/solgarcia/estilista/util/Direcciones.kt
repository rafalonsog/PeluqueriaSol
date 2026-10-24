package com.solgarcia.estilista.util

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Direcciones postales: sugerencias mientras se escribe y apertura en el mapa.
 *
 * Las sugerencias se piden a OpenStreetMap (Nominatim) y, como apoyo, al
 * geocodificador del propio móvil (el que usa Google en la mayoría de los
 * Android). Ninguno de los dos necesita clave ni cuenta, así que la app sigue
 * instalándose con un solo APK. Si el móvil no tiene internet, el campo
 * funciona igual: la dirección se escribe a mano y se guarda sin problema.
 *
 * Cuando la app tiene permiso de ubicación aproximada, las direcciones se
 * ordenan por cercanía al móvil y se le indica a Nominatim la zona en la que se
 * está trabajando. La ubicación no se guarda en la app.
 */

/** Cuántos caracteres hay que escribir antes de pedir sugerencias. */
private const val MINIMO_CARACTERES = 4

/** Cuántos resultados se piden a cada buscador antes de ordenarlos y recortar. */
private const val RESULTADOS_PEDIDOS = 10

/** Cuántas sugerencias se muestran debajo del campo. */
private const val RESULTADOS_MOSTRADOS = 6

/** Tiempo mínimo entre dos peticiones a Nominatim (uso responsable del servicio). */
private const val TIEMPO_ENTRE_NOMINATIM_MS = 1_000L

/** Media anchura y media altura de la zona que se prioriza, en grados. */
private const val RADIO_LATITUD = 0.18
private const val RADIO_LONGITUD = 0.25

/** Tiempo que se conserva la última ubicación conocida. */
private const val CACHE_UBICACION_MS = 10 * 60 * 1000L

/** Una ubicación más antigua que esto se intenta renovar. */
private const val UBICACION_VIEJA_MS = 24 * 60 * 60 * 1000L

private data class Resultado(
    val texto: String,
    val latitud: Double?,
    val longitud: Double?,
)

@Volatile
private var cacheUbicacion: Pair<Double, Double>? = null

@Volatile
private var cacheUbicacionMs = 0L

@Volatile
private var ultimaPeticionNominatimMs = 0L

/** Indica si la app puede consultar una ubicación aproximada. */
fun tienePermisoUbicacion(contexto: Context): Boolean =
    ContextCompat.checkSelfPermission(
        contexto,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

/**
 * Devuelve una ubicación aproximada del móvil, o null si no hay permiso o no
 * se conoce ninguna. Se usa solo para ordenar las sugerencias y para pedir a
 * los buscadores que prioricen la zona; no se guarda en la app.
 */
suspend fun ubicacionAproximada(contexto: Context): Pair<Double, Double>? {
    if (!tienePermisoUbicacion(contexto)) return null

    val ahora = System.currentTimeMillis()
    cacheUbicacion?.let { guardada ->
        if (ahora - cacheUbicacionMs < CACHE_UBICACION_MS) return guardada
    }

    val gestor = contexto.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return null

    val ultima = ubicacionesConocidas(gestor).maxByOrNull { it.time }
    val elegida = if (ultima != null && ahora - ultima.time < UBICACION_VIEJA_MS) {
        ultima
    } else {
        obtenerUbicacionActual(gestor, contexto) ?: ultima
    } ?: return null

    return (elegida.latitude to elegida.longitude).also { ubicacion ->
        cacheUbicacion = ubicacion
        cacheUbicacionMs = ahora
    }
}

private fun ubicacionesConocidas(gestor: LocationManager): List<Location> =
    listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    ).mapNotNull { proveedor ->
        try {
            if (gestor.isProviderEnabled(proveedor)) {
                gestor.getLastKnownLocation(proveedor)
            } else {
                null
            }
        } catch (e: SecurityException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

private suspend fun obtenerUbicacionActual(
    gestor: LocationManager,
    contexto: Context,
): Location? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

    val proveedor = try {
        when {
            gestor.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                LocationManager.NETWORK_PROVIDER
            gestor.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER
            else -> return null
        }
    } catch (e: IllegalArgumentException) {
        return null
    }

    return withTimeoutOrNull(2_500) {
        suspendCancellableCoroutine { continuacion ->
            val cancelacion = CancellationSignal()
            continuacion.invokeOnCancellation { cancelacion.cancel() }
            try {
                gestor.getCurrentLocation(
                    proveedor,
                    cancelacion,
                    ContextCompat.getMainExecutor(contexto),
                ) { ubicacion ->
                    if (continuacion.isActive) continuacion.resume(ubicacion)
                }
            } catch (e: SecurityException) {
                if (continuacion.isActive) continuacion.resume(null)
            } catch (e: IllegalArgumentException) {
                if (continuacion.isActive) continuacion.resume(null)
            }
        }
    }
}

/**
 * Devuelve direcciones parecidas a [consulta], de la más probable a la menos.
 *
 * Se limpia primero lo que no ayuda al buscador (piso, puerta, «C/»…). Después
 * se consultan Nominatim y el geocodificador del móvil, se juntan los resultados
 * y se ordenan por cercanía. Si no aparece nada, se prueba sin el número de
 * portal y, como último recurso, con un buscador más tolerante con nombres
 * parciales. Ante cualquier fallo (sin internet, servidor caído…) devuelve una
 * lista vacía en vez de dar un error.
 */
suspend fun buscarDirecciones(
    consulta: String,
    contexto: Context? = null,
): List<String> = withContext(Dispatchers.IO) {
    val texto = limpiarDireccion(consulta)
    if (texto.length < MINIMO_CARACTERES) return@withContext emptyList()

    val centro = contexto?.let { ubicacionAproximada(it) }

    val deNominatim = buscarEnNominatim(texto, centro)
    val deGeocoder = if (contexto != null && deNominatim.size < RESULTADOS_MOSTRADOS) {
        buscarEnGeocoder(contexto, texto)
    } else {
        emptyList()
    }
    var resultados = unirResultados(deNominatim, deGeocoder)

    // Muchas veces el número de portal no está en el mapa, pero la calle sí.
    if (resultados.isEmpty()) {
        val sinPortal = sinNumeroDePortal(texto)
        if (sinPortal != null) {
            val deNominatimSinPortal = buscarEnNominatim(sinPortal, centro)
            val deGeocoderSinPortal = if (contexto != null &&
                deNominatimSinPortal.size < RESULTADOS_MOSTRADOS
            ) {
                buscarEnGeocoder(contexto, sinPortal)
            } else {
                emptyList()
            }
            resultados = unirResultados(deNominatimSinPortal, deGeocoderSinPortal)
        }
    }

    // Último recurso: un buscador que tolera mejor los nombres parciales.
    if (resultados.isEmpty()) {
        resultados = unirResultados(buscarEnPhoton(texto, centro), emptyList())
    }

    ordenarPorCercania(resultados, centro).map { it.texto }
}

/**
 * Junta los resultados de las dos fuentes alternándolos, para que ninguna de
 * las dos llene ella sola la lista. Después quita repetidos y recorta.
 */
private fun unirResultados(
    primera: List<Resultado>,
    segunda: List<Resultado>,
): List<Resultado> {
    if (primera.isEmpty()) return recortar(segunda)
    if (segunda.isEmpty()) return recortar(primera)

    val salida = ArrayList<Resultado>(primera.size + segunda.size)
    val maximo = maxOf(primera.size, segunda.size)
    for (indice in 0 until maximo) {
        primera.getOrNull(indice)?.let { salida += it }
        segunda.getOrNull(indice)?.let { salida += it }
    }
    return recortar(salida)
}

private fun recortar(resultados: List<Resultado>): List<Resultado> =
    resultados
        .distinctBy { claveResultado(it) }
        .distinctBy { normalizarTextoDireccion(it.texto) }
        .take(RESULTADOS_MOSTRADOS)

/** Clave para no repetir el mismo punto geográfico dos veces. */
private fun claveResultado(resultado: Resultado): String {
    val latitud = resultado.latitud
    val longitud = resultado.longitud
    return if (latitud != null && longitud != null) {
        val latitudRedonda = (latitud * 100_000).roundToLong()
        val longitudRedonda = (longitud * 100_000).roundToLong()
        "geo:$latitudRedonda,$longitudRedonda"
    } else {
        "txt:${normalizarTextoDireccion(resultado.texto)}"
    }
}

/**
 * Nominatim pide como máximo una petición por segundo. Las búsquedas ya van
 * espaciadas por el campo de texto, pero el reintento sin portal puede llegar
 * justo detrás y conviene esperar un poco.
 */
private suspend fun esperarTurnoNominatim() {
    val ahora = SystemClock.elapsedRealtime()
    val espera = TIEMPO_ENTRE_NOMINATIM_MS - (ahora - ultimaPeticionNominatimMs)
    if (espera > 0) delay(espera)
    ultimaPeticionNominatimMs = SystemClock.elapsedRealtime()
}

private suspend fun buscarEnNominatim(
    texto: String,
    centro: Pair<Double, Double>?,
): List<Resultado> {
    esperarTurnoNominatim()
    val direccion = construirUrl(texto, centro)
    val conexion = try {
        (URL(direccion).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "SolGarciaEstilista/1.0 (uso personal)")
            setRequestProperty("Accept-Language", "es")
        }
    } catch (e: Exception) {
        return emptyList()
    }

    return try {
        if (conexion.responseCode !in 200..299) return emptyList()
        val cuerpo = conexion.inputStream.bufferedReader().use { it.readText() }
        val lista = JSONArray(cuerpo)
        (0 until lista.length()).mapNotNull { indice ->
            val objeto = lista.optJSONObject(indice) ?: return@mapNotNull null
            val nombre = limpiarTextoMostrado(objeto.optString("display_name"))
                .takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            Resultado(
                texto = nombre,
                latitud = objeto.optString("lat").toDoubleOrNull(),
                longitud = objeto.optString("lon").toDoubleOrNull(),
            )
        }
    } catch (e: Exception) {
        emptyList()
    } finally {
        conexion.disconnect()
    }
}

private fun construirUrl(
    texto: String,
    centro: Pair<Double, Double>?,
): String = buildString {
    append("https://nominatim.openstreetmap.org/search")
    append("?format=jsonv2&limit=").append(RESULTADOS_PEDIDOS)
    append("&countrycodes=es&dedupe=1&accept-language=es&q=")
    append(URLEncoder.encode(texto, "UTF-8"))
    if (centro != null) {
        val (latitud, longitud) = centro
        val minLat = (latitud - RADIO_LATITUD).coerceIn(-90.0, 90.0)
        val maxLat = (latitud + RADIO_LATITUD).coerceIn(-90.0, 90.0)
        val minLon = (longitud - RADIO_LONGITUD).coerceIn(-180.0, 180.0)
        val maxLon = (longitud + RADIO_LONGITUD).coerceIn(-180.0, 180.0)
        // bounded=0 significa «prefiere esta zona, pero no descartes el resto».
        append("&viewbox=")
        append(minLon).append(',').append(minLat).append(',')
        append(maxLon).append(',').append(maxLat)
        append("&bounded=0")
    }
}

/**
 * El geocodificador del sistema usa el proveedor del móvil (normalmente Google)
 * y suele encontrar direcciones que OpenStreetMap todavía no tiene. Se usa como
 * apoyo, nunca como única fuente.
 */
@Suppress("DEPRECATION")
private fun buscarEnGeocoder(contexto: Context, consulta: String): List<Resultado> {
    if (!Geocoder.isPresent()) return emptyList()

    val geocoder = try {
        Geocoder(contexto, Locale("es", "ES"))
    } catch (e: Exception) {
        return emptyList()
    }

    val direcciones = try {
        geocoder.getFromLocationName(consulta, RESULTADOS_PEDIDOS)
    } catch (e: Exception) {
        null
    } ?: return emptyList()

    return direcciones.mapNotNull { direccion ->
        val pais = direccion.countryCode
        if (!pais.isNullOrBlank() && !pais.equals("ES", ignoreCase = true)) {
            return@mapNotNull null
        }
        val texto = textoDeGeocoder(direccion) ?: return@mapNotNull null
        val latitud = direccion.latitude.takeIf { it.isFinite() && it in -90.0..90.0 }
        val longitud = direccion.longitude.takeIf { it.isFinite() && it in -180.0..180.0 }
        if (latitud == null || longitud == null || (latitud == 0.0 && longitud == 0.0)) {
            Resultado(texto, null, null)
        } else {
            Resultado(texto, latitud, longitud)
        }
    }
}

private fun textoDeGeocoder(direccion: Address): String? {
    val linea = direccion.getAddressLine(0)
        ?.let { limpiarTextoMostrado(it) }
        ?.takeIf { it.isNotBlank() }
    if (linea != null) return linea

    val via = listOfNotNull(
        direccion.thoroughfare?.takeIf { it.isNotBlank() },
        direccion.subThoroughfare?.takeIf { it.isNotBlank() },
    ).joinToString(" ").trim()
    val partes = listOfNotNull(
        via.takeIf { it.isNotBlank() },
        direccion.locality?.takeIf { it.isNotBlank() },
        direccion.subAdminArea?.takeIf { it.isNotBlank() },
        direccion.adminArea?.takeIf { it.isNotBlank() },
        direccion.postalCode?.takeIf { it.isNotBlank() },
    )
    return partes.joinToString(", ")
        .let { limpiarTextoMostrado(it) }
        .takeIf { it.isNotBlank() }
}

/**
 * Photon usa los mismos datos de OpenStreetMap, pero tolera mejor las búsquedas
 * parciales («Plaza del Pilar» en lugar de «Plaza de Nuestra Señora del Pilar»).
 * Solo se consulta si las otras dos fuentes no han devuelto nada.
 */
private suspend fun buscarEnPhoton(
    texto: String,
    centro: Pair<Double, Double>?,
): List<Resultado> {
    val direccion = construirUrlPhoton(texto, centro)
    val conexion = try {
        (URL(direccion).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "SolGarciaEstilista/1.0 (uso personal)")
            setRequestProperty("Accept-Language", "es")
        }
    } catch (e: Exception) {
        return emptyList()
    }

    return try {
        if (conexion.responseCode !in 200..299) return emptyList()
        val cuerpo = conexion.inputStream.bufferedReader().use { it.readText() }
        val lista = JSONObject(cuerpo).optJSONArray("features") ?: return emptyList()
        (0 until lista.length()).mapNotNull { indice ->
            val punto = lista.optJSONObject(indice) ?: return@mapNotNull null
            val propiedades = punto.optJSONObject("properties") ?: return@mapNotNull null
            val pais = propiedades.optString("countrycode")
            if (pais.isNotBlank() && !pais.equals("ES", ignoreCase = true)) {
                return@mapNotNull null
            }
            val nombre = textoDePhoton(propiedades) ?: return@mapNotNull null
            val coordenadas = punto.optJSONObject("geometry")
                ?.optJSONArray("coordinates")
            val longitud = coordenadas?.optDouble(0)
                ?.takeIf { it.isFinite() && it in -180.0..180.0 }
            val latitud = coordenadas?.optDouble(1)
                ?.takeIf { it.isFinite() && it in -90.0..90.0 }
            Resultado(nombre, latitud, longitud)
        }
    } catch (e: Exception) {
        emptyList()
    } finally {
        conexion.disconnect()
    }
}

private fun construirUrlPhoton(
    texto: String,
    centro: Pair<Double, Double>?,
): String = buildString {
    append("https://photon.komoot.io/api/?q=")
    append(URLEncoder.encode(texto, "UTF-8"))
    append("&limit=").append(RESULTADOS_PEDIDOS)
    if (centro != null) {
        append("&lat=").append(centro.first)
        append("&lon=").append(centro.second)
    }
}

private fun textoDePhoton(propiedades: JSONObject): String? {
    val nombre = propiedades.optString("name").trim()
    val calle = propiedades.optString("street").trim()
    val numero = propiedades.optString("housenumber").trim()
    val ciudad = listOf(
        propiedades.optString("city"),
        propiedades.optString("town"),
        propiedades.optString("village"),
        propiedades.optString("municipality"),
    ).firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val provincia = propiedades.optString("state").trim()
    val codigo = propiedades.optString("postcode").trim()

    val via = when {
        calle.isNotBlank() && numero.isNotBlank() -> "$calle $numero"
        calle.isNotBlank() -> calle
        else -> nombre
    }
    if (via.isBlank()) return null

    val municipio = listOf(codigo, ciudad)
        .filter { it.isNotBlank() }
        .joinToString(" ")

    val partes = buildList {
        if (nombre.isNotBlank() &&
            !nombre.equals(calle, ignoreCase = true) &&
            !via.startsWith(nombre, ignoreCase = true)
        ) {
            add(nombre)
        }
        add(via)
        if (municipio.isNotBlank()) add(municipio)
        if (provincia.isNotBlank() && !provincia.equals(ciudad, ignoreCase = true)) {
            add(provincia)
        }
    }
    return limpiarTextoMostrado(partes.joinToString(", ")).takeIf { it.isNotBlank() }
}

private fun ordenarPorCercania(
    resultados: List<Resultado>,
    centro: Pair<Double, Double>?,
): List<Resultado> {
    if (centro == null) return resultados
    val (latitud, longitud) = centro
    return resultados.sortedBy { resultado ->
        val lat = resultado.latitud
        val lon = resultado.longitud
        if (lat == null || lon == null) {
            Double.MAX_VALUE
        } else {
            distanciaMetros(latitud, longitud, lat, lon)
        }
    }
}

/** Distancia en metros entre dos puntos (fórmula del semiverseno). */
private fun distanciaMetros(
    latitud1: Double,
    longitud1: Double,
    latitud2: Double,
    longitud2: Double,
): Double {
    val radioTierra = 6_371_000.0
    val dLat = Math.toRadians(latitud2 - latitud1)
    val dLon = Math.toRadians(longitud2 - longitud1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(latitud1)) *
        cos(Math.toRadians(latitud2)) *
        sin(dLon / 2).pow(2)
    return 2 * radioTierra * asin(min(1.0, sqrt(a)))
}

/**
 * Abre [direccion] en Google Maps. Si la app de mapas no está instalada (o no
 * entiende el enlace), se abre en el navegador.
 */
fun abrirEnMapa(contexto: Context, direccion: String) {
    val consulta = Uri.encode(direccion)
    val enLaApp = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$consulta"))
        .setPackage("com.google.android.apps.maps")
    try {
        contexto.startActivity(enLaApp)
    } catch (e: ActivityNotFoundException) {
        val enElNavegador = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$consulta"),
        )
        try {
            contexto.startActivity(enElNavegador)
        } catch (e2: ActivityNotFoundException) {
            // No hay ninguna aplicación capaz de abrir un mapa.
        }
    }
}
