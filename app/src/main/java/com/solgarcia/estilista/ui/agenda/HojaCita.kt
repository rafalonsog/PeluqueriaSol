package com.solgarcia.estilista.ui.agenda

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.datos.CitaServicio
import com.solgarcia.estilista.datos.ModoBorradoSerie
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.EtiquetaEstado
import com.solgarcia.estilista.ui.componentes.FilaDato
import com.solgarcia.estilista.ui.componentes.citaAtrasada
import com.solgarcia.estilista.ui.componentes.citaEnFuturo
import com.solgarcia.estilista.ui.componentes.OpcionDialogo
import com.solgarcia.estilista.ui.componentes.ubicacionMostrada
import com.solgarcia.estilista.ui.componentes.sonidoAlTocar
import com.solgarcia.estilista.ui.componentes.vibracionLigera
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.ui.theme.EstadoCobrado
import com.solgarcia.estilista.ui.theme.EstadoCobradoOscuro
import com.solgarcia.estilista.ui.theme.LetraEstadoCobrado
import com.solgarcia.estilista.ui.theme.LetraEstadoCobradoOscuro
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.util.FORMATO_DIA_LARGO
import com.solgarcia.estilista.util.abrirEnMapa
import com.solgarcia.estilista.util.aCentimos
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.duracionLegible
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.eurosSinSimbolo
import com.solgarcia.estilista.util.hoyEpoch
import com.solgarcia.estilista.util.minutosAHora
import kotlinx.coroutines.launch

/** Hoja inferior con las acciones que se pueden hacer sobre una cita. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaCita(
    cita: Cita,
    nombreCliente: String?,
    servicios: List<CitaServicio> = emptyList(),
    onCerrar: () -> Unit,
    onEditar: () -> Unit,
    onPagar: (Int, MetodoPago) -> Unit,
    onPendiente: (Int) -> Unit,
    onCancelar: () -> Unit,
    onReabrir: () -> Unit,
    onBorrar: (ModoBorradoSerie) -> Unit,
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val contexto = LocalContext.current
    var dialogoPago by remember { mutableStateOf(false) }
    var dialogoPendiente by remember { mutableStateOf(false) }
    var dialogoBorrar by remember { mutableStateOf(false) }
    var avisoAntesDeEmpezar by remember { mutableStateOf<AccionCobro?>(null) }

    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = estadoHoja) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .sonidoAlTocar()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${minutosAHora(cita.horaMinutos)} · ${cita.tituloServicio}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = nombreCliente ?: "Sin cliente asignado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                EtiquetaEstado(cita.estado, atrasada = citaAtrasada(cita))
            }

            Spacer(Modifier.height(12.dp))
            ubicacionMostrada(cita)?.let { lugar ->
                if (cita.enCasa) {
                    FilaDato("Lugar", lugar)
                } else {
                    FilaDato(
                        etiqueta = "Lugar",
                        valor = lugar,
                        alPulsar = { abrirEnMapa(contexto, lugar) },
                    )
                }
            }
            if (servicios.size > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Servicios",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                servicios.forEach { linea ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = linea.nombre,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = duracionLegible(linea.duracionMinutos),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = euros(linea.precioCentimos),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                FilaDato("Duración total", duracionLegible(cita.duracionMinutos))
                FilaDato("Importe previsto", euros(cita.importePrevistoCentimos))
            } else {
                FilaDato("Duración", duracionLegible(cita.duracionMinutos))
                FilaDato("Importe previsto", euros(cita.importePrevistoCentimos))
            }
            if (cita.estado == EstadoCita.PAGADO) {
                FilaDato(
                    etiqueta = "Cobrado",
                    valor = "${euros(cita.importeCobradoCentimos ?: 0)} · ${cita.metodoPago?.etiqueta ?: ""}",
                )
            }
            cita.notas?.takeIf { it.isNotBlank() }?.let { FilaDato("Notas", it) }

            Spacer(Modifier.height(16.dp))

            when (cita.estado) {
                EstadoCita.PAGADO -> {
                    OutlinedButton(
                        onClick = onReabrir,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Reabrir la cita")
                    }
                }

                EstadoCita.CANCELADO -> {
                    OutlinedButton(
                        onClick = onReabrir,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Recuperar la cita")
                    }
                }

                else -> {
                    Button(
                        onClick = {
                            if (citaEnFuturo(cita)) {
                                avisoAntesDeEmpezar = AccionCobro.PAGAR
                            } else {
                                dialogoPago = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Marcar como pagada")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (citaEnFuturo(cita)) {
                                avisoAntesDeEmpezar = AccionCobro.PENDIENTE
                            } else {
                                dialogoPendiente = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.HourglassEmpty, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Queda sin pagar")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onCancelar,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Cancelar la cita")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onEditar, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Editar")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { dialogoBorrar = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.size(8.dp))
                Text("Borrar", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (dialogoPago) {
        DialogoImporte(
            titulo = "¿Cuánto se ha cobrado?",
            importeInicial = cita.importeCobradoCentimos ?: cita.importePrevistoCentimos,
            conMetodo = true,
            metodoInicial = cita.metodoPago ?: MetodoPago.EFECTIVO,
            onCancelar = { dialogoPago = false },
            onAceptar = { importe, metodo ->
                dialogoPago = false
                onPagar(importe, metodo ?: MetodoPago.EFECTIVO)
            },
        )
    }

    if (dialogoPendiente) {
        DialogoImporte(
            titulo = "¿Cuánto queda por cobrar?",
            importeInicial = cita.importePrevistoCentimos,
            conMetodo = false,
            metodoInicial = MetodoPago.EFECTIVO,
            onCancelar = { dialogoPendiente = false },
            onAceptar = { importe, _ ->
                dialogoPendiente = false
                onPendiente(importe)
            },
        )
    }

    avisoAntesDeEmpezar?.let { accion ->
        val consecuencia = when (accion) {
            AccionCobro.PAGAR -> "como pagada"
            AccionCobro.PENDIENTE -> "como pendiente de pago"
        }
        DialogoApp(
            titulo = "La cita aún no ha empezado",
            onCerrar = { avisoAntesDeEmpezar = null },
            botonPrincipal = {
                TextButton(
                    onClick = {
                        avisoAntesDeEmpezar = null
                        when (accion) {
                            AccionCobro.PAGAR -> dialogoPago = true
                            AccionCobro.PENDIENTE -> dialogoPendiente = true
                        }
                    }
                ) { Text("Continuar") }
            },
            botonSecundario = {
                TextButton(onClick = { avisoAntesDeEmpezar = null }) { Text("Cancelar") }
            },
        ) {
            Text(
                text = "Es ${cuandoEsLaCita(cita)}. Si continúas, la cita se guardará " +
                    "$consecuencia antes de que se realice. ¿Quieres continuar?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (dialogoBorrar) {
        if (cita.serieId == null) {
            DialogoApp(
                titulo = "Borrar la cita",
                onCerrar = { dialogoBorrar = false },
                botonPrincipal = {
                    TextButton(onClick = {
                        dialogoBorrar = false
                        onBorrar(ModoBorradoSerie.SOLO_ESTA)
                    }) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
                },
                botonSecundario = { TextButton(onClick = { dialogoBorrar = false }) { Text("Cancelar") } },
            ) {
                Text(
                    text = "Esta cita se borrará y no se podrá recuperar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            DialogoApp(
                titulo = "Es una cita repetida",
                onCerrar = { dialogoBorrar = false },
                botonPrincipal = { TextButton(onClick = { dialogoBorrar = false }) { Text("Cancelar") } },
                botonSecundario = null,
            ) {
                Text(
                    text = "¿Qué quieres borrar?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OpcionDialogo("Esta y las siguientes") {
                    dialogoBorrar = false
                    onBorrar(ModoBorradoSerie.ESTA_Y_SIGUIENTES)
                }
                OpcionDialogo("Toda la serie") {
                    dialogoBorrar = false
                    onBorrar(ModoBorradoSerie.TODA_LA_SERIE)
                }
                OpcionDialogo("Solo esta") {
                    dialogoBorrar = false
                    onBorrar(ModoBorradoSerie.SOLO_ESTA)
                }
            }
        }
    }
}

/** Diálogo para escribir un importe y, si procede, elegir la forma de pago. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoImporte(
    titulo: String,
    importeInicial: Int,
    conMetodo: Boolean,
    metodoInicial: MetodoPago,
    onCancelar: () -> Unit,
    onAceptar: (Int, MetodoPago?) -> Unit,
) {
    var texto by remember { mutableStateOf(eurosSinSimbolo(importeInicial)) }
    var metodo by remember { mutableStateOf(metodoInicial) }
    val importe = aCentimos(texto)
    val vibrar = vibracionNormal()

    DialogoApp(
        titulo = titulo,
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = {
                    // Al confirmar el importe cobrado.
                    vibrar()
                    importe?.let { onAceptar(it, if (conMetodo) metodo else null) }
                },
                enabled = importe != null,
            ) { Text("Guardar") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    ) {
        CampoTexto(
            valor = texto,
            etiqueta = "Importe",
            onValorCambia = { texto = it },
            tipoTeclado = KeyboardType.Decimal,
            sufijo = "€",
        )
        if (conMetodo) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Forma de pago",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MetodoPago.entries.forEach { opcion ->
                    BotonMetodoPago(
                        etiqueta = opcion.etiqueta,
                        elegido = metodo == opcion,
                        onClick = { metodo = opcion },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * Botón para elegir la forma de pago. El elegido se pinta con el color de
 * «cobrado», el mismo que llevará la cita al guardarla.
 */
@Composable
private fun BotonMetodoPago(
    etiqueta: String,
    elegido: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val oscuro = marca.esOscuro
    val vibrar = vibracionLigera()
    val fondo = if (elegido) {
        if (oscuro) EstadoCobradoOscuro else EstadoCobrado
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val letra = when {
        elegido && oscuro -> LetraEstadoCobradoOscuro
        elegido -> LetraEstadoCobrado
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = {
            // Al elegir la forma de pago, vibración suave.
            vibrar()
            onClick()
        },
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = fondo,
        contentColor = letra,
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (elegido) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        )
    }
}

/** Texto auxiliar con el importe formateado, usado en varias pantallas. */
@Composable
fun TextoImporte(centimos: Int, modifier: Modifier = Modifier) {
    Text(
        text = euros(centimos),
        modifier = modifier,
        fontWeight = FontWeight.SemiBold,
    )
}

/** Acciones de cobro que avisan si la cita todavía no ha empezado. */
private enum class AccionCobro { PAGAR, PENDIENTE }

/** «hoy», «mañana» o la fecha larga, seguido de la hora de la cita. */
private fun cuandoEsLaCita(cita: Cita): String {
    val hoy = hoyEpoch()
    val dia = when (cita.fecha) {
        hoy -> "hoy"
        hoy + 1 -> "mañana"
        else -> "el ${cita.fecha.aFecha().format(FORMATO_DIA_LARGO)}"
    }
    return "$dia a las ${minutosAHora(cita.horaMinutos)}"
}

/**
 * Envuelve la hoja de la cita con las acciones ya conectadas al modelo de vista,
 * para no repetir lo mismo en la agenda del día, la semana y el mes.
 */
@Composable
fun HojaCitaConAcciones(
    vm: AgendaViewModel,
    cita: Cita,
    clientes: Map<Long, com.solgarcia.estilista.datos.Cliente>,
    onCerrar: () -> Unit,
    onEditar: (Cita) -> Unit,
) {
    val alcance = rememberCoroutineScope()
    var servicios by remember(cita.id) { mutableStateOf(emptyList<CitaServicio>()) }
    LaunchedEffect(cita.id) {
        servicios = vm.serviciosDeCita(cita.id)
    }
    HojaCita(
        cita = cita,
        nombreCliente = cita.clienteId?.let { clientes[it]?.nombre },
        servicios = servicios,
        onCerrar = onCerrar,
        onEditar = { onEditar(cita) },
        onPagar = { importe, metodo ->
            onCerrar()
            alcance.launch { vm.marcarPagada(cita, importe, metodo) }
        },
        onPendiente = { importe ->
            onCerrar()
            alcance.launch { vm.marcarPendienteDePago(cita, importe) }
        },
        onCancelar = {
            onCerrar()
            alcance.launch { vm.cancelar(cita) }
        },
        onReabrir = {
            onCerrar()
            alcance.launch { vm.reabrir(cita) }
        },
        onBorrar = { modo ->
            onCerrar()
            alcance.launch { vm.borrar(cita, modo) }
        },
    )
}
