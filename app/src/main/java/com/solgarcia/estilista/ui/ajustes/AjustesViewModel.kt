package com.solgarcia.estilista.ui.ajustes

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.CopiaDrive
import com.solgarcia.estilista.datos.Importador
import com.solgarcia.estilista.datos.Repositorio
import com.solgarcia.estilista.datos.ResultadoCopia
import com.solgarcia.estilista.datos.ResultadoImportacion
import com.solgarcia.estilista.notificaciones.Notificaciones
import com.solgarcia.estilista.notificaciones.ProgramadorAviso
import com.solgarcia.estilista.notificaciones.ProgramadorCopia
import com.solgarcia.estilista.notificaciones.ProgramadorRecordatorios
import com.solgarcia.estilista.util.RegistroFallos
import com.solgarcia.estilista.util.RegistroVida
import com.solgarcia.estilista.util.hoyEpoch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AjustesViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    val horaAviso: StateFlow<Int> = repositorio.observarHoraDelAviso()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            Repositorio.HORA_AVISO_POR_DEFECTO,
        )

    val horaRecordatorios: StateFlow<Int> = repositorio.observarHoraDeRecordatorios()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            Repositorio.HORA_RECORDATORIOS_POR_DEFECTO,
        )

    var exportando by mutableStateOf(false)
        private set

    fun marcarExportando(valor: Boolean) {
        exportando = valor
    }

    var importando by mutableStateOf(false)
        private set

    /** Resumen de la última importación, mientras se está enseñando. */
    var resultadoImportacion by mutableStateOf<ResultadoImportacion?>(null)
        private set

    fun cerrarResultadoImportacion() {
        resultadoImportacion = null
    }

    /** Lee la plantilla de facturación que el usuario ha elegido y la carga. */
    fun importar(archivo: Uri) {
        if (importando) return
        importando = true
        resultadoImportacion = null
        viewModelScope.launch {
            val resultado = try {
                withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val entrada = app.contentResolver.openInputStream(archivo)
                        ?: return@withContext ResultadoImportacion(
                            error = "No se ha podido abrir el archivo elegido.",
                        )
                    entrada.use { Importador.importar(repositorio, it) }
                }
            } catch (e: Exception) {
                ResultadoImportacion(
                    error = "No se ha podido leer el archivo: ${e.message}",
                )
            }
            resultadoImportacion = resultado
            importando = false
        }
    }

    suspend fun guardarHoraAviso(minutos: Int) {
        repositorio.guardarHoraDelAviso(minutos)
        ProgramadorAviso.programar(getApplication(), minutos)
    }

    suspend fun guardarHoraRecordatorios(minutos: Int) {
        repositorio.guardarHoraDeRecordatorios(minutos)
        ProgramadorRecordatorios.programar(getApplication(), minutos)
    }

    // ------------------------------------------------------------------
    // Copia diaria en Google Drive
    // ------------------------------------------------------------------

    val copiaActiva: StateFlow<Boolean> = repositorio.observarCopiaActiva()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Carpeta de Drive elegida, o null si todavía no hay ninguna. */
    val carpetaDeCopia: StateFlow<String?> = repositorio.observarCarpetaDeCopia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val nombreCarpetaDeCopia: StateFlow<String?> = repositorio.observarNombreDeCarpeta()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Momento de la última copia, en milisegundos. 0 si no hay ninguna. */
    val ultimaCopia: StateFlow<Long> = repositorio.observarUltimaCopia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    var copiando by mutableStateOf(false)
        private set

    /** Guarda la carpeta de Drive elegida, activa la copia y hace la primera. */
    suspend fun guardarCarpetaDeCopia(uri: Uri): String {
        val app = getApplication<Application>()

        // El permiso se guarda para siempre: así la copia funciona sin volver a
        // preguntar nada, aunque se reinicie el móvil.
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (e: Exception) {
            return "No se ha podido guardar el permiso de esa carpeta. Prueba con otra."
        }
        if (!CopiaDrive.carpetaLista(app, uri.toString())) {
            return "No se ha podido guardar el permiso de esa carpeta. Prueba con otra."
        }

        val nombre = withContext(Dispatchers.IO) {
            CopiaDrive.nombreDeCarpeta(app, uri.toString())
        } ?: "Carpeta de Drive"
        repositorio.guardarCarpetaDeCopia(uri.toString(), nombre)
        repositorio.guardarCopiaActiva(true)
        ProgramadorCopia.programar(app)

        return copiarAhora()
    }

    /** Activa o desactiva la copia de todos los días. */
    suspend fun cambiarCopiaAutomatica(activa: Boolean) {
        repositorio.guardarCopiaActiva(activa)
        val app = getApplication<Application>()
        if (activa) {
            ProgramadorCopia.programar(app)
        } else {
            ProgramadorCopia.cancelar(app)
        }
    }

    /**
     * Copia ahora mismo y devuelve el mensaje que hay que enseñar. Es lo que se
     * usa al elegir la carpeta y con el botón «Copiar ahora», para que se vea al
     * momento que funciona.
     */
    suspend fun copiarAhora(): String {
        if (copiando) return "Ya se está copiando el archivo…"
        copiando = true
        return try {
            val resultado = withContext(Dispatchers.IO) {
                CopiaDrive.copiar(getApplication(), repositorio)
            }
            when (resultado) {
                is ResultadoCopia.Hecha ->
                    "Copia hecha en Google Drive: ${CopiaDrive.NOMBRE_ARCHIVO}."
                is ResultadoCopia.Fallo -> resultado.motivo
            }
        } finally {
            copiando = false
        }
    }

    /** Comprueba de verdad que las notificaciones llegan. */
    fun probarAviso(): Boolean = Notificaciones.mostrarPrueba(getApplication())

    /**
     * Comprueba el aviso de recordatorios y su enlace con la hoja de mañana.
     * Respeta la misma condición que el aviso automático: solo se envía si hay
     * alguna cita pendiente para mañana.
     */
    suspend fun probarRecordatorio(): ResultadoPruebaRecordatorio {
        val manana = hoyEpoch() + 1
        if (repositorio.citasPendientesSinRecordar(manana).isEmpty()) {
            return ResultadoPruebaRecordatorio.SIN_CITAS
        }
        return if (Notificaciones.mostrarPruebaRecordatorio(getApplication())) {
            ResultadoPruebaRecordatorio.ENVIADO
        } else {
            ResultadoPruebaRecordatorio.SIN_PERMISO
        }
    }

    fun permisoDeAvisosConcedido(): Boolean =
        Notificaciones.permisoConcedido(getApplication())

    /** Motivo por el que el aviso podría salir sin sonido, si lo hay. */
    fun motivoAvisoSinSonido(): String? =
        Notificaciones.motivoSinSonido(getApplication())

    /** Traza del último cierre inesperado, si lo ha habido. */
    fun ultimoFallo(): String? = RegistroFallos.leer(getApplication())

    fun borrarUltimoFallo() = RegistroFallos.borrar(getApplication())

    /** Cuándo se ha abierto y cerrado la app, para investigar cierres raros. */
    fun registroDeVida(): String? = RegistroVida.leer(getApplication())

    fun borrarRegistroDeVida() = RegistroVida.borrar(getApplication())

    val repositorioDeDatos: Repositorio get() = repositorio
}

/** Resultado de la prueba manual del aviso de recordatorios. */
enum class ResultadoPruebaRecordatorio {
    SIN_CITAS,
    ENVIADO,
    SIN_PERMISO,
}
