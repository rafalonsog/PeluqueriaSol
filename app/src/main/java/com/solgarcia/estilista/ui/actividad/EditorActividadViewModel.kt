package com.solgarcia.estilista.ui.actividad

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.datos.Solape
import com.solgarcia.estilista.datos.solapesDe
import com.solgarcia.estilista.modelo.CategoriaActividad
import com.solgarcia.estilista.util.hoyEpoch
import kotlinx.coroutines.launch

/** Formulario para crear o editar una actividad personal. */
class EditorActividadViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    private var cargado = false
    private var original: Actividad? = null

    var actividadId by mutableStateOf(-1L)
        private set
    var titulo by mutableStateOf("")
    var categoria by mutableStateOf(CategoriaActividad.OTRA)
    var fecha by mutableStateOf(hoyEpoch())
    var todoElDia by mutableStateOf(false)
    var horaMinutos by mutableStateOf(10 * 60)
    var duracionTexto by mutableStateOf("60")
    var ubicacion by mutableStateOf("")
    var notas by mutableStateOf("")

    var listo by mutableStateOf(false)
        private set

    val esEdicion: Boolean get() = actividadId > 0
    val duracion: Int get() = duracionTexto.toIntOrNull()?.coerceIn(5, 600) ?: 60

    private val duracionValida: Boolean
        get() = todoElDia || (duracionTexto.toIntOrNull()?.let { it in 5..600 } == true)

    val puedeGuardar: Boolean get() = titulo.isNotBlank() && duracionValida

    fun cargar(actividadIdArg: Long, fechaArg: Long) {
        if (cargado) return
        cargado = true
        viewModelScope.launch {
            if (actividadIdArg > 0) {
                repositorio.actividad(actividadIdArg)?.let { poblar(it) }
            } else if (fechaArg > 0) {
                fecha = fechaArg
            }
            listo = true
        }
    }

    private fun poblar(actividad: Actividad) {
        original = actividad
        actividadId = actividad.id
        titulo = actividad.titulo
        categoria = actividad.categoria
        fecha = actividad.fecha
        todoElDia = actividad.todoElDia
        horaMinutos = actividad.horaMinutos ?: 10 * 60
        duracionTexto = (actividad.duracionMinutos ?: 60).toString()
        ubicacion = actividad.ubicacion.orEmpty()
        notas = actividad.notas.orEmpty()
    }

    /** Entradas de ese día que se cruzan con esta actividad. */
    suspend fun solapes(): List<Solape> {
        val inicio = if (todoElDia) 0 else horaMinutos
        val fin = if (todoElDia) 24 * 60 else inicio + duracion
        return solapesDe(
            inicioMinutos = inicio,
            finMinutos = fin,
            citasDelDia = repositorio.citasDelDiaAhora(fecha),
            actividadesDelDia = repositorio.actividadesDelDiaAhora(fecha),
            actividadExcluida = actividadId.takeIf { it > 0 },
        )
    }

    /** Guarda la actividad. Si ya existía, conserva su id y su fecha de creación. */
    suspend fun guardar() {
        val tituloFinal = titulo.trim()
        if (tituloFinal.isBlank()) return

        val base = original
        val actividad = if (base != null) {
            base.copy(
                titulo = tituloFinal,
                fecha = fecha,
                todoElDia = todoElDia,
                horaMinutos = if (todoElDia) null else horaMinutos,
                duracionMinutos = if (todoElDia) null else duracion,
                categoria = categoria,
                ubicacion = ubicacion.trim().ifBlank { null },
                notas = notas.trim().ifBlank { null },
            )
        } else {
            Actividad(
                titulo = tituloFinal,
                fecha = fecha,
                todoElDia = todoElDia,
                horaMinutos = if (todoElDia) null else horaMinutos,
                duracionMinutos = if (todoElDia) null else duracion,
                categoria = categoria,
                ubicacion = ubicacion.trim().ifBlank { null },
                notas = notas.trim().ifBlank { null },
            )
        }
        repositorio.guardarActividad(actividad)
    }

    suspend fun borrar() {
        if (actividadId <= 0) return
        repositorio.actividad(actividadId)?.let { repositorio.borrarActividad(it) }
    }
}
