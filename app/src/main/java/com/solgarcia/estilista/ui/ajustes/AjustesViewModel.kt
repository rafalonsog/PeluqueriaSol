package com.solgarcia.estilista.ui.ajustes

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Importador
import com.solgarcia.estilista.datos.Repositorio
import com.solgarcia.estilista.datos.ResultadoImportacion
import com.solgarcia.estilista.notificaciones.Notificaciones
import com.solgarcia.estilista.notificaciones.ProgramadorAviso
import com.solgarcia.estilista.util.RegistroFallos
import com.solgarcia.estilista.util.RegistroVida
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

    /** Comprueba de verdad que las notificaciones llegan. */
    fun probarAviso(): Boolean = Notificaciones.mostrarPrueba(getApplication())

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
