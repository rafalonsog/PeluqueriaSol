package com.solgarcia.estilista.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Direcciones postales: sugerencias mientras se escribe y apertura en el mapa.
 *
 * Las sugerencias se piden a OpenStreetMap (servicio Nominatim). Es gratuito y
 * no necesita ninguna clave ni cuenta, así que la app sigue instalándose con un
 * solo APK. Si el móvil no tiene internet, el campo funciona igual: la
 * dirección se escribe a mano y se guarda sin problema.
 */

/** Cuántos caracteres hay que escribir antes de pedir sugerencias. */
private const val MINIMO_CARACTERES = 4

/**
 * Devuelve direcciones parecidas a [consulta], de la más probable a la menos.
 *
 * Se limita a España y a seis resultados, que es lo que cabe cómodamente
 * debajo del campo. Ante cualquier fallo (sin internet, servidor caído…)
 * devuelve una lista vacía en vez de dar un error.
 */
suspend fun buscarDirecciones(consulta: String): List<String> = withContext(Dispatchers.IO) {
    val texto = consulta.trim()
    if (texto.length < MINIMO_CARACTERES) return@withContext emptyList()

    val direccion = "https://nominatim.openstreetmap.org/search" +
        "?format=jsonv2&limit=6&countrycodes=es&q=" +
        URLEncoder.encode(texto, "UTF-8")

    val conexion = (URL(direccion).openConnection() as HttpURLConnection).apply {
        connectTimeout = 6000
        readTimeout = 6000
        setRequestProperty("User-Agent", "SolGarciaEstilista/1.0 (uso personal)")
        setRequestProperty("Accept-Language", "es")
    }

    try {
        if (conexion.responseCode !in 200..299) return@withContext emptyList()
        val cuerpo = conexion.inputStream.bufferedReader().use { it.readText() }
        val lista = JSONArray(cuerpo)
        (0 until lista.length()).mapNotNull { indice ->
            lista.optJSONObject(indice)
                ?.optString("display_name")
                ?.replace(Regex(",\\s*España\\s*$"), "")
                ?.takeIf { it.isNotBlank() }
        }
    } catch (e: Exception) {
        emptyList()
    } finally {
        conexion.disconnect()
    }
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
