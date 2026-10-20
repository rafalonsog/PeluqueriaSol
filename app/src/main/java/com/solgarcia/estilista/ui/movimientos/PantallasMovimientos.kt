package com.solgarcia.estilista.ui.movimientos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.Gasto
import com.solgarcia.estilista.datos.IngresoRapido
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.ui.agenda.NavegadorPeriodo
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.BotonFlotanteCristal
import com.solgarcia.estilista.ui.componentes.ContenidoCristal
import com.solgarcia.estilista.ui.componentes.CampoSelector
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.DialogoFecha
import com.solgarcia.estilista.ui.componentes.IconoFecha
import com.solgarcia.estilista.ui.componentes.Medidas
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.TarjetaDato
import com.solgarcia.estilista.ui.componentes.tamCifraDeResumen
import com.solgarcia.estilista.ui.componentes.rememberCristal
import com.solgarcia.estilista.ui.componentes.vibracionLigera
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.ui.navegacion.BarraInferior
import com.solgarcia.estilista.ui.navegacion.Rutas
import com.solgarcia.estilista.ui.navegacion.SeccionPrincipal
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.FORMATO_MES_LARGO
import com.solgarcia.estilista.util.aCentimos
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.eurosSinSimbolo
import com.solgarcia.estilista.util.hoyEpoch
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngresosScreen(
    vm: MovimientosViewModel,
    onNavegar: (String) -> Unit,
) {
    val mes by vm.mes.collectAsStateWithLifecycle()
    val citas by vm.citasDelMes.collectAsStateWithLifecycle()
    val rapidos by vm.rapidosDelMes.collectAsStateWithLifecycle()
    val clientes by vm.clientes.collectAsStateWithLifecycle()
    val pendiente by vm.totalPendienteDePago.collectAsStateWithLifecycle()

    val alcance = rememberCoroutineScope()
    var mostrarDialogo by remember { mutableStateOf(false) }
    var filaEnEdicion by remember { mutableStateOf<FilaIngreso?>(null) }
    val vibrar = vibracionLigera()
    val cristal = rememberCristal()

    val filas = vm.filasDeIngresos(citas, rapidos, clientes)
    val total = filas.sumOf { it.importeCentimos }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Ingresos",
                subtitulo = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
            )
        },
        floatingActionButton = {
            BotonFlotanteCristal(
                texto = "Ingreso rápido",
                icono = Icons.Filled.Add,
                onClick = { mostrarDialogo = true },
                cristal = cristal,
            )
        },
        bottomBar = { BarraInferior(SeccionPrincipal.INGRESOS) { onNavegar(it.ruta) } },
    ) { relleno ->
        ContenidoCristal(cristal) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(relleno),
                contentPadding = Medidas.listaConBoton,
                verticalArrangement = Arrangement.spacedBy(Medidas.entreElementos),
            ) {
                item {
                    NavegadorPeriodo(
                        texto = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
                        onAnterior = vm::mesAnterior,
                        onSiguiente = vm::mesSiguiente,
                        onActual = vm::irAlMesActual,
                        textoActual = "Ir al mes actual",
                        esActual = mes == java.time.YearMonth.now(),
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tamCifra = tamCifraDeResumen(listOf(euros(total), euros(pendiente)))
                        TarjetaDato(
                            titulo = "Cobrado",
                            valor = euros(total),
                            modifier = Modifier.weight(1f),
                            tamCifra = tamCifra,
                        )
                        TarjetaDato(
                            titulo = "Sin cobrar",
                            valor = euros(pendiente),
                            modifier = Modifier.weight(1f),
                            tamCifra = tamCifra,
                        )
                    }
                }

                if (filas.isEmpty()) {
                    item {
                        SinDatos(
                            "No hay ingresos registrados en este mes.\n" +
                                "Los cobros de las citas aparecen aquí al marcarlas como pagadas."
                        )
                    }
                } else {
                    items(filas) { fila ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    // Al tocar la tarjeta de un cobro, vibración suave.
                                    vibrar()
                                    val cita = fila.cita
                                    if (cita != null) {
                                        onNavegar(Rutas.AGENDA)
                                    } else {
                                        filaEnEdicion = fila
                                    }
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fila.concepto,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = buildString {
                                            append(fila.fecha.aFecha().format(FORMATO_FECHA_CORTA))
                                            fila.detalle?.let { append(" · $it") }
                                            fila.metodoPago?.let { append(" · ${it.etiqueta}") }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = euros(fila.importeCentimos),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogo) {
        DialogoIngresoRapido(
            ingreso = null,
            onCancelar = { mostrarDialogo = false },
            onGuardar = { ingreso ->
                mostrarDialogo = false
                alcance.launch { vm.guardarIngresoRapido(ingreso) }
            },
        )
    }

    filaEnEdicion?.let { fila ->
        DialogoIngresoRapido(
            ingreso = fila.rapido,
            onCancelar = { filaEnEdicion = null },
            onGuardar = { ingreso ->
                filaEnEdicion = null
                alcance.launch { vm.guardarIngresoRapido(ingreso) }
            },
            onBorrar = fila.rapido?.let { rapido ->
                {
                    filaEnEdicion = null
                    alcance.launch { vm.borrarIngresoRapido(rapido) }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GastosScreen(
    vm: MovimientosViewModel,
    onNavegar: (String) -> Unit,
) {
    val mes by vm.mes.collectAsStateWithLifecycle()
    val gastos by vm.gastosDelMes.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var mostrarDialogo by remember { mutableStateOf(false) }
    var enEdicion by remember { mutableStateOf<Gasto?>(null) }
    val vibrar = vibracionLigera()
    val cristal = rememberCristal()

    val total = gastos.sumOf { it.importeCentimos }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Gastos",
                subtitulo = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
            )
        },
        floatingActionButton = {
            BotonFlotanteCristal(
                texto = "Nuevo gasto",
                icono = Icons.Filled.Add,
                onClick = { mostrarDialogo = true },
                cristal = cristal,
            )
        },
        bottomBar = { BarraInferior(SeccionPrincipal.GASTOS) { onNavegar(it.ruta) } },
    ) { relleno ->
        ContenidoCristal(cristal) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(relleno),
                contentPadding = Medidas.listaConBoton,
                verticalArrangement = Arrangement.spacedBy(Medidas.entreElementos),
            ) {
                item {
                    NavegadorPeriodo(
                        texto = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
                        onAnterior = vm::mesAnterior,
                        onSiguiente = vm::mesSiguiente,
                        onActual = vm::irAlMesActual,
                        textoActual = "Ir al mes actual",
                        esActual = mes == java.time.YearMonth.now(),
                    )
                }
                item {
                    TarjetaDato(
                        titulo = "Gastado",
                        valor = euros(total),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (gastos.isEmpty()) {
                    item { SinDatos("No hay gastos apuntados en este mes.") }
                } else {
                    items(gastos, key = { it.id }) { gasto ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    // Al tocar la tarjeta de un gasto, vibración suave.
                                    vibrar()
                                    enEdicion = gasto
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = gasto.nombre.ifBlank { "Productos" },
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = listOfNotNull(
                                            gasto.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                                            gasto.nota?.takeIf { it.isNotBlank() },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = euros(gasto.importeCentimos),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogo) {
        DialogoGasto(
            gasto = null,
            onCancelar = { mostrarDialogo = false },
            onGuardar = { gasto ->
                mostrarDialogo = false
                alcance.launch { vm.guardarGasto(gasto) }
            },
        )
    }

    enEdicion?.let { gasto ->
        DialogoGasto(
            gasto = gasto,
            onCancelar = { enEdicion = null },
            onGuardar = { editado ->
                enEdicion = null
                alcance.launch { vm.guardarGasto(editado) }
            },
            onBorrar = {
                enEdicion = null
                alcance.launch { vm.borrarGasto(gasto) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoIngresoRapido(
    ingreso: IngresoRapido?,
    onCancelar: () -> Unit,
    onGuardar: (IngresoRapido) -> Unit,
    onBorrar: (() -> Unit)? = null,
) {
    var concepto by remember { mutableStateOf(ingreso?.concepto.orEmpty()) }
    var importe by remember {
        mutableStateOf(ingreso?.let { eurosSinSimbolo(it.importeCentimos) }.orEmpty())
    }
    var metodo by remember { mutableStateOf(ingreso?.metodoPago ?: MetodoPago.EFECTIVO) }
    var fecha by remember { mutableStateOf(ingreso?.fecha ?: hoyEpoch()) }
    var elegirFecha by remember { mutableStateOf(false) }
    val vibrarAlGuardar = vibracionNormal()
    val vibrarAlElegir = vibracionLigera()

    val importeCentimos = aCentimos(importe)

    DialogoApp(
        titulo = if (ingreso == null) "Nuevo ingreso" else "Editar ingreso",
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = {
                    // Al confirmar que se ha creado o guardado el ingreso.
                    vibrarAlGuardar()
                    onGuardar(
                        (ingreso ?: IngresoRapido(
                            fecha = fecha,
                            concepto = "",
                            importeCentimos = 0,
                            metodoPago = metodo,
                        )).copy(
                            concepto = concepto.trim(),
                            importeCentimos = importeCentimos ?: 0,
                            metodoPago = metodo,
                            fecha = fecha,
                        )
                    )
                },
                enabled = concepto.isNotBlank() && importeCentimos != null && importeCentimos != 0,
            ) { Text("Guardar") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    ) {
        CampoTexto(
            valor = concepto,
            etiqueta = "Concepto",
            onValorCambia = { concepto = it },
            soporte = "Por ejemplo: venta de champú",
        )
        Spacer(Modifier.height(10.dp))
        CampoTexto(
            valor = importe,
            etiqueta = "Importe",
            onValorCambia = { importe = it },
            tipoTeclado = KeyboardType.Decimal,
            sufijo = "€",
        )
        Spacer(Modifier.height(10.dp))
        CampoSelector(
            etiqueta = "Fecha",
            valor = fecha.aFecha().format(FORMATO_FECHA_CORTA),
            icono = IconoFecha,
            onClick = { elegirFecha = true },
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Forma de pago",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MetodoPago.entries.forEach { opcion ->
                FilterChip(
                    selected = metodo == opcion,
                    onClick = {
                        // Al elegir la forma de pago, vibración suave.
                        vibrarAlElegir()
                        metodo = opcion
                    },
                    label = { Text(opcion.etiqueta) },
                )
            }
        }
        if (onBorrar != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onBorrar) {
                Text("Borrar este ingreso", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (elegirFecha) {
        DialogoFecha(
            fechaInicial = fecha.aFecha(),
            onCancelar = { elegirFecha = false },
            onAceptar = {
                elegirFecha = false
                fecha = it.toEpochDay()
            },
        )
    }
}

@Composable
private fun DialogoGasto(
    gasto: Gasto?,
    onCancelar: () -> Unit,
    onGuardar: (Gasto) -> Unit,
    onBorrar: (() -> Unit)? = null,
) {
    var nombre by remember { mutableStateOf(gasto?.nombre.orEmpty()) }
    var importe by remember {
        mutableStateOf(gasto?.let { eurosSinSimbolo(it.importeCentimos) }.orEmpty())
    }
    var nota by remember { mutableStateOf(gasto?.nota.orEmpty()) }
    var fecha by remember { mutableStateOf(gasto?.fecha ?: hoyEpoch()) }
    var elegirFecha by remember { mutableStateOf(false) }
    val vibrar = vibracionNormal()

    val importeCentimos = aCentimos(importe)

    DialogoApp(
        titulo = if (gasto == null) "Nuevo gasto" else "Editar gasto",
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = {
                    // Al confirmar que se ha creado o guardado el gasto.
                    vibrar()
                    onGuardar(
                        (gasto ?: Gasto(fecha = fecha, importeCentimos = 0)).copy(
                            fecha = fecha,
                            importeCentimos = importeCentimos ?: 0,
                            nombre = nombre.trim(),
                            nota = nota.trim().ifBlank { null },
                        )
                    )
                },
                enabled = nombre.isNotBlank() && importeCentimos != null && importeCentimos != 0,
            ) { Text("Guardar") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    ) {
        CampoTexto(
            valor = nombre,
            etiqueta = "Nombre del gasto",
            onValorCambia = { nombre = it },
            soporte = "Por ejemplo: champú, tinte, guantes…",
        )
        Spacer(Modifier.height(10.dp))
        CampoTexto(
            valor = importe,
            etiqueta = "Importe",
            onValorCambia = { importe = it },
            tipoTeclado = KeyboardType.Decimal,
            sufijo = "€",
        )
        Spacer(Modifier.height(10.dp))
        CampoTexto(
            valor = nota,
            etiqueta = "Nota (opcional)",
            onValorCambia = { nota = it },
            soporte = "Por ejemplo: para la clienta de los martes",
        )
        Spacer(Modifier.height(10.dp))
        CampoSelector(
            etiqueta = "Fecha",
            valor = fecha.aFecha().format(FORMATO_FECHA_CORTA),
            icono = IconoFecha,
            onClick = { elegirFecha = true },
        )
        if (onBorrar != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onBorrar) {
                Text("Borrar este gasto", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (elegirFecha) {
        DialogoFecha(
            fechaInicial = fecha.aFecha(),
            onCancelar = { elegirFecha = false },
            onAceptar = {
                elegirFecha = false
                fecha = it.toEpochDay()
            },
        )
    }
}
