package com.solgarcia.estilista.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.CampoDireccion
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoConfirmacion
import com.solgarcia.estilista.ui.componentes.EtiquetaEstado
import com.solgarcia.estilista.ui.componentes.citaAtrasada
import com.solgarcia.estilista.ui.componentes.FilaDato
import com.solgarcia.estilista.ui.componentes.IconoUbicacion
import com.solgarcia.estilista.ui.componentes.TituloSeccion
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.minutosAHora
import kotlinx.coroutines.launch

@Composable
fun EditorClienteScreen(
    vm: EditorClienteViewModel,
    clienteId: Long,
    onVolver: () -> Unit,
    onGuardado: (Long) -> Unit,
) {
    LaunchedEffect(Unit) { vm.cargar(clienteId) }

    val citas by vm.citas.collectAsStateWithLifecycle()
    val resumen = resumirCliente(citas)
    val alcance = rememberCoroutineScope()
    val vibrar = vibracionNormal()
    var confirmarBorrado by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = if (vm.esEdicion) "Ficha del cliente" else "Nuevo cliente",
                onVolver = onVolver,
                acciones = {
                    if (vm.esEdicion) {
                        IconButton(onClick = { confirmarBorrado = true }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Borrar cliente",
                            )
                        }
                    }
                },
            )
        },
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            CampoTexto(
                valor = vm.nombre,
                etiqueta = "Nombre",
                onValorCambia = { vm.nombre = it },
            )
            Spacer(Modifier.height(10.dp))
            CampoTexto(
                valor = vm.telefono,
                etiqueta = "Teléfono",
                onValorCambia = { vm.telefono = it },
                tipoTeclado = KeyboardType.Phone,
            )
            Spacer(Modifier.height(10.dp))
            CampoDireccion(
                valor = vm.ubicacion,
                etiqueta = "Dirección",
                onValorCambia = { vm.ubicacion = it },
                icono = IconoUbicacion,
                soporte = "Calle, número, piso… Se copia sola en las citas de este cliente.",
            )
            Spacer(Modifier.height(10.dp))
            CampoTexto(
                valor = vm.notas,
                etiqueta = "Notas",
                onValorCambia = { vm.notas = it },
                lineas = 3,
            )

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    // Al confirmar que se ha creado o guardado la clienta.
                    vibrar()
                    alcance.launch {
                        // Se vuelve a la pantalla desde la que se abrió el editor
                        // (normalmente la lista de clientes, no la agenda).
                        onGuardado(vm.guardar())
                    }
                },
                enabled = vm.puedeGuardar,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Guardar")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Cancelar")
            }

            if (vm.esEdicion) {
                Spacer(Modifier.height(28.dp))
                TituloSeccion("Resumen del cliente")
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        FilaDato("Citas realizadas", resumen.numeroCitas.toString())
                        FilaDato("Total cobrado", euros(resumen.cobradoCentimos))
                        FilaDato(
                            etiqueta = "Pendiente de cobro",
                            valor = euros(resumen.pendienteCentimos),
                        )
                        FilaDato(
                            etiqueta = "Última visita",
                            valor = resumen.ultimaVisita?.aFecha()?.format(FORMATO_FECHA_CORTA) ?: "—",
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                TituloSeccion("Historial de citas")

                if (citas.isEmpty()) {
                    Text(
                        text = "Este cliente todavía no tiene citas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    citas.forEach { cita ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cita.fecha.aFecha().format(FORMATO_FECHA_CORTA) +
                                        " · " + minutosAHora(cita.horaMinutos),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = cita.tituloServicio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column {
                                EtiquetaEstado(cita.estado, atrasada = citaAtrasada(cita))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = euros(
                                        cita.importeCobradoCentimos ?: cita.importePrevistoCentimos
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (confirmarBorrado) {
        DialogoConfirmacion(
            titulo = "Borrar el cliente",
            mensaje = "Se borrará la ficha del cliente. Sus citas se conservarán, pero quedarán " +
                "sin cliente asignado. Esta acción no se puede deshacer.",
            textoAceptar = "Borrar",
            onCancelar = { confirmarBorrado = false },
            onAceptar = {
                confirmarBorrado = false
                alcance.launch {
                    vm.borrar()
                    onVolver()
                }
            },
        )
    }
}
