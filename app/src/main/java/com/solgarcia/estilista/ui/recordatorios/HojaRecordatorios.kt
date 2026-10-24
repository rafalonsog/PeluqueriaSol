package com.solgarcia.estilista.ui.recordatorios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.R
import com.solgarcia.estilista.ui.componentes.DialogoConfirmacion
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.sonidoAlTocar
import com.solgarcia.estilista.util.EstadoTelefono
import com.solgarcia.estilista.util.abrirWhatsApp
import com.solgarcia.estilista.util.conPrefijoEspana
import com.solgarcia.estilista.util.fechaLarga
import com.solgarcia.estilista.util.mensajeRecordatorio
import com.solgarcia.estilista.util.minutosAHora

/**
 * Hoja a pantalla completa con las citas de mañana que siguen pendientes.
 *
 * Se abre desde un único sitio, [RecordatoriosViewModel.abrir], tanto al tocar
 * el icono de la agenda como al tocar el aviso del móvil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaRecordatorios(
    vm: RecordatoriosViewModel,
    onCerrar: () -> Unit,
    onEditarCliente: (Long) -> Unit,
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val citas by vm.citas.collectAsStateWithLifecycle()
    val dia by vm.dia.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    var confirmarPrefijo by remember { mutableStateOf<RecordatorioCita?>(null) }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estadoHoja,
        modifier = Modifier.fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .sonidoAlTocar()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Citas de mañana",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = fechaLarga(dia),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onCerrar) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                }
            }

            Spacer(Modifier.height(4.dp))

            val lista = citas
            if (lista != null && lista.isNotEmpty()) {
                val porRecordar = lista.count { it.cita.recordatorioEnviadoEn == null }
                Text(
                    text = if (porRecordar == 0) {
                        "Todo recordado"
                    } else {
                        "$porRecordar de ${lista.size} por recordar"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            error?.let { texto ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = texto,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(8.dp))

            when {
                lista == null -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                lista.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    SinDatos(
                        "No hay citas pendientes para mañana.\nSolo entran las que siguen en «Pendiente».",
                        icono = Icons.Filled.EventAvailable,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(lista, key = { it.cita.id }) { recordatorio ->
                        TarjetaRecordatorio(
                            recordatorio = recordatorio,
                            onWhatsApp = { telefono ->
                                val mensaje = mensajeRecordatorio(
                                    nombre = recordatorio.nombre,
                                    hora = minutosAHora(recordatorio.cita.horaMinutos),
                                )
                                if (abrirWhatsApp(contexto, telefono.numero, mensaje)) {
                                    error = null
                                    vm.marcarRecordada(recordatorio.cita)
                                } else {
                                    error = "No se ha podido abrir WhatsApp. " +
                                        "Comprueba que esté instalado en el móvil."
                                }
                            },
                            onDeshacer = { vm.deshacerRecordatorio(recordatorio.cita) },
                            onAgregarPrefijo = { confirmarPrefijo = recordatorio },
                            onEditarCliente = {
                                recordatorio.cliente?.let { cliente ->
                                    onEditarCliente(cliente.id)
                                }
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onCerrar,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Cerrar")
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    confirmarPrefijo?.let { recordatorio ->
        val telefono = recordatorio.telefono as? EstadoTelefono.FaltaPrefijo
        if (telefono != null) {
            DialogoConfirmacion(
                titulo = "Añadir +34",
                mensaje = "Se guardará el teléfono de ${recordatorio.nombre} como " +
                    "${conPrefijoEspana(telefono.numero)}. Así podrás enviarle el " +
                    "recordatorio por WhatsApp.",
                textoAceptar = "Añadir +34",
                onCancelar = { confirmarPrefijo = null },
                onAceptar = {
                    vm.agregarPrefijoEspana(recordatorio)
                    confirmarPrefijo = null
                },
            )
        }
    }
}

@Composable
private fun TarjetaRecordatorio(
    recordatorio: RecordatorioCita,
    onWhatsApp: (EstadoTelefono.Valido) -> Unit,
    onDeshacer: () -> Unit,
    onAgregarPrefijo: () -> Unit,
    onEditarCliente: () -> Unit,
) {
    val cita = recordatorio.cita
    val telefono = recordatorio.telefono
    val recordada = cita.recordatorioEnviadoEn != null

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${minutosAHora(cita.horaMinutos)} · ${recordatorio.nombre}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = cita.tituloServicio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (recordada) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Recordada",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (recordada) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Recordada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDeshacer) {
                        Text("Deshacer")
                    }
                }
            } else if (recordatorio.cliente == null) {
                AvisoTelefono(
                    texto = "Esta cita no tiene clienta asignada.",
                    accion = null,
                )
            } else {
                when (telefono) {
                    is EstadoTelefono.Valido -> Button(
                        onClick = { onWhatsApp(telefono) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_whatsapp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar por WhatsApp")
                    }

                    is EstadoTelefono.FaltaPrefijo -> AvisoTelefono(
                        texto = "Falta el prefijo internacional. Si es un número español, " +
                            "puedes añadir +34.",
                        accion = "Añadir +34",
                        onAccion = onAgregarPrefijo,
                        segundaAccion = "Revisar ficha",
                        onSegundaAccion = onEditarCliente,
                    )

                    is EstadoTelefono.SinTelefono -> AvisoTelefono(
                        texto = "Esta clienta no tiene teléfono guardado.",
                        accion = "Añadir teléfono",
                        onAccion = onEditarCliente,
                    )

                    is EstadoTelefono.Invalido -> AvisoTelefono(
                        texto = "El teléfono no tiene un prefijo internacional válido.",
                        accion = "Revisar ficha",
                        onAccion = onEditarCliente,
                    )
                }
            }
        }
    }
}

@Composable
private fun AvisoTelefono(
    texto: String,
    accion: String?,
    onAccion: () -> Unit = {},
    segundaAccion: String? = null,
    onSegundaAccion: () -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
    if (accion != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            if (segundaAccion != null) {
                TextButton(onClick = onSegundaAccion) { Text(segundaAccion) }
            }
            TextButton(onClick = onAccion) { Text(accion) }
        }
    }
}
