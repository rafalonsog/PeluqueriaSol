package com.solgarcia.estilista.ui.recordatorios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.notificaciones.Notificaciones
import com.solgarcia.estilista.util.EstadoTelefono
import com.solgarcia.estilista.util.conPrefijoEspana
import com.solgarcia.estilista.util.estadoTelefono
import com.solgarcia.estilista.util.hoyEpoch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Estado de la hoja de recordatorios de WhatsApp.
 *
 * Es el único sitio desde el que se abre la hoja: tanto el icono de la agenda
 * como el aviso del móvil llaman a [abrir]. Así no hay dos recorridos distintos
 * que mantener.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordatoriosViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    private val _visible = MutableStateFlow(false)
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    /** Día que se está enseñando. Se recalcula cada vez que se abre la hoja. */
    private val _dia = MutableStateFlow(hoyEpoch() + 1)
    val dia: StateFlow<Long> = _dia.asStateFlow()

    /**
     * Citas pendientes del día, con su clienta y el estado de su teléfono.
     * Mientras es null se están cargando los datos.
     */
    val citas: StateFlow<List<RecordatorioCita>?> = _dia
        .flatMapLatest { fecha ->
            combine(
                repositorio.observarCitasPendientesDelDia(fecha),
                repositorio.observarClientes(),
            ) { citasDelDia, clientes ->
                val porId = clientes.associateBy { it.id }
                citasDelDia.map { cita ->
                    val cliente = cita.clienteId?.let(porId::get)
                    RecordatorioCita(
                        cita = cita,
                        cliente = cliente,
                        telefono = estadoTelefono(cliente?.telefono),
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Abre la hoja con las citas del día siguiente. */
    fun abrir() {
        // Al abrir la lista, el aviso ya ha cumplido su función.
        Notificaciones.cancelarRecordatorio(getApplication())
        _dia.value = hoyEpoch() + 1
        _visible.value = true
    }

    fun cerrar() {
        _visible.value = false
    }

    /** Marca la cita como recordada al abrir WhatsApp. */
    fun marcarRecordada(cita: Cita) {
        viewModelScope.launch { repositorio.marcarRecordatorio(cita) }
    }

    /** Vuelve a dejar la cita pendiente de recordar. */
    fun deshacerRecordatorio(cita: Cita) {
        viewModelScope.launch { repositorio.marcarRecordatorio(cita, null) }
    }

    /**
     * Corrige un teléfono español de nueve cifras añadiéndole «+34». Solo se
     * llama después de que la usuaria lo confirme.
     */
    fun agregarPrefijoEspana(recordatorio: RecordatorioCita) {
        val cliente = recordatorio.cliente ?: return
        val telefono = recordatorio.telefono as? EstadoTelefono.FaltaPrefijo ?: return
        viewModelScope.launch {
            repositorio.guardarTelefono(cliente, conPrefijoEspana(telefono.numero))
        }
    }
}

/** Una cita de mañana lista para enseñar y recordar. */
data class RecordatorioCita(
    val cita: Cita,
    val cliente: Cliente?,
    val telefono: EstadoTelefono,
) {
    val nombre: String
        get() = cliente?.nombre?.trim().orEmpty().ifBlank { "Sin clienta" }
}
