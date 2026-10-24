package com.solgarcia.estilista.ui.cita

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.CitaServicio
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.datos.ModoBorradoSerie
import com.solgarcia.estilista.datos.ModoEdicionSerie
import com.solgarcia.estilista.datos.Solape
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.CampoDireccion
import com.solgarcia.estilista.ui.componentes.CampoSelector
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.DialogoFecha
import com.solgarcia.estilista.ui.componentes.DialogoHora
import com.solgarcia.estilista.ui.componentes.DialogoSeleccion
import com.solgarcia.estilista.ui.componentes.DialogoSeleccionBuscable
import com.solgarcia.estilista.ui.componentes.DialogoSeleccionMultiple
import com.solgarcia.estilista.ui.componentes.DialogoSolape
import com.solgarcia.estilista.ui.componentes.IconoCliente
import com.solgarcia.estilista.ui.componentes.IconoFecha
import com.solgarcia.estilista.ui.componentes.IconoHora
import com.solgarcia.estilista.ui.componentes.IconoUbicacion
import com.solgarcia.estilista.ui.componentes.TituloSeccion
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.aCentimos
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.duracionLegible
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.eurosSinSimbolo
import com.solgarcia.estilista.util.minutosAHora
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorCitaScreen(
    vm: EditorCitaViewModel,
    citaId: Long,
    fechaArg: Long,
    horaArg: Int,
    clienteCreado: Long,
    onClienteCreadoVisto: () -> Unit,
    onVolver: () -> Unit,
    onNuevoCliente: () -> Unit,
) {
    LaunchedEffect(Unit) { vm.cargar(citaId, fechaArg, horaArg) }

    // Si se ha creado un cliente desde aquí, se selecciona solo.
    LaunchedEffect(clienteCreado) {
        if (clienteCreado > 0) {
            vm.seleccionarClienteNuevo(clienteCreado)
            onClienteCreadoVisto()
        }
    }

    val clientes by vm.clientes.collectAsStateWithLifecycle()
    val servicios by vm.servicios.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    val vibrar = vibracionNormal()

    var dialogoCliente by remember { mutableStateOf(false) }
    var dialogoServicios by remember { mutableStateOf(false) }
    var lineaEditando by remember { mutableStateOf<Int?>(null) }
    var dialogoFecha by remember { mutableStateOf(false) }
    var dialogoHora by remember { mutableStateOf(false) }
    var dialogoModo by remember { mutableStateOf(false) }
    var dialogoBorrar by remember { mutableStateOf(false) }
    var solapes by remember { mutableStateOf(emptyList<Solape>()) }
    var dialogoSolape by remember { mutableStateOf(false) }
    var comprobandoSolapes by remember { mutableStateOf(false) }

    val nombreCliente = clientes.firstOrNull { it.id == vm.clienteId }?.nombre

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = if (vm.esEdicion) "Editar cita" else "Nueva cita",
                subtitulo = vm.fecha.aFecha().format(FORMATO_FECHA_CORTA) +
                    " · " + minutosAHora(vm.horaMinutos),
                onVolver = onVolver,
                acciones = {
                    if (vm.esEdicion) {
                        IconButton(onClick = { dialogoBorrar = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Borrar")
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
            TituloSeccion("Servicios", icono = Icons.Filled.ContentCut)
            if (vm.lineas.isEmpty()) {
                Text(
                    text = "Añade al menos un servicio para poder guardar la cita.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp),
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        vm.lineas.forEachIndexed { indice, linea ->
                            FilaServicioCita(
                                linea = linea,
                                onEditar = { lineaEditando = indice },
                                onQuitar = { vm.quitarLinea(indice) },
                            )
                            if (indice != vm.lineas.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { dialogoServicios = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text("Añadir servicio")
            }
            Spacer(Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Duración total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            duracionLegible(vm.duracion),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Importe total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            euros(vm.importeCentimos),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }

            TituloSeccion("Cliente")
            CampoSelector(
                etiqueta = "Cliente",
                valor = nombreCliente ?: "Sin cliente",
                icono = IconoCliente,
                onClick = { dialogoCliente = true },
            )
            // Con la letra muy grande los dos botones no caben en una sola
            // fila. FlowRow los baja a la siguiente línea en vez de dejar
            // «Quitar» fuera de la pantalla.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.Center,
            ) {
                TextButton(onClick = onNuevoCliente) { Text("Añadir cliente nuevo") }
                // Al editar una cita ya creada no se puede dejar sin cliente.
                if (!vm.esEdicion && vm.clienteId != null) {
                    TextButton(onClick = { vm.aplicarCliente(null) }) { Text("Quitar") }
                }
            }

            TituloSeccion("Cuándo")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoSelector(
                    etiqueta = "Fecha",
                    valor = vm.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                    icono = IconoFecha,
                    onClick = { dialogoFecha = true },
                    // La fecha es más larga que la hora: se lleva un poco más
                    // de ancho para que ambas quepan con la letra grande.
                    modifier = Modifier.weight(1.2f),
                    textoAccion = null,
                    ajustarTexto = true,
                )
                CampoSelector(
                    etiqueta = "Hora",
                    valor = minutosAHora(vm.horaMinutos),
                    icono = IconoHora,
                    onClick = { dialogoHora = true },
                    modifier = Modifier.weight(0.8f),
                    textoAccion = null,
                    ajustarTexto = true,
                )
            }

            TituloSeccion("Dónde", icono = IconoUbicacion)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("En mi casa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "La cita se hace en tu casa, no en la del cliente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = vm.enCasa, onCheckedChange = { vm.enCasa = it })
                }
            }
            if (vm.enCasa) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "En la agenda aparecerá como «En mi casa».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            } else {
                Spacer(Modifier.height(10.dp))
                CampoDireccion(
                    valor = vm.ubicacion,
                    etiqueta = "Dirección de la cita",
                    onValorCambia = { vm.ubicacion = it },
                    icono = IconoUbicacion,
                    soporte = if (nombreCliente != null) {
                        "Se copia de la dirección de $nombreCliente. Puedes cambiarla."
                    } else {
                        "Calle, número, piso…"
                    },
                )
            }

            TituloSeccion("Notas")
            CampoTexto(
                valor = vm.notas,
                etiqueta = "Notas",
                onValorCambia = { vm.notas = it },
                lineas = 3,
            )

            if (!vm.esEdicion) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Repetir esta cita", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Se crearán varias citas seguidas, por ejemplo cada 4 semanas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = vm.repetir, onCheckedChange = { vm.repetir = it })
                }
                if (vm.repetir) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CampoTexto(
                            valor = vm.semanasTexto,
                            etiqueta = "Cada",
                            onValorCambia = { vm.semanasTexto = it },
                            tipoTeclado = KeyboardType.Number,
                            sufijo = "semanas",
                            modifier = Modifier.weight(1f),
                        )
                        CampoTexto(
                            valor = vm.ocurrenciasTexto,
                            etiqueta = "Número de citas",
                            onValorCambia = { vm.ocurrenciasTexto = it },
                            tipoTeclado = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else if (vm.serieId != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Esta cita forma parte de una serie. Al guardar podrás decidir si el cambio " +
                        "afecta solo a esta cita, a esta y las siguientes, o a toda la serie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (!comprobandoSolapes) {
                        comprobandoSolapes = true
                        // Al confirmar que se ha creado o guardado la cita.
                        vibrar()
                        alcance.launch {
                            try {
                                val encontrados = vm.solapes()
                                if (encontrados.isNotEmpty()) {
                                    solapes = encontrados
                                    dialogoSolape = true
                                } else if (vm.esEdicion && vm.serieId != null) {
                                    dialogoModo = true
                                } else {
                                    vm.guardar(ModoEdicionSerie.SOLO_ESTA)
                                    onVolver()
                                }
                            } finally {
                                comprobandoSolapes = false
                            }
                        }
                    }
                },
                enabled = vm.puedeGuardar && !comprobandoSolapes,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Guardar")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Cancelar")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (dialogoServicios) {
        val disponibles = servicios.filter { servicio ->
            servicio.activo || vm.lineas.any { linea -> linea.servicioId == servicio.id }
        }
        DialogoSeleccionMultiple(
            titulo = "Elegir servicios",
            opciones = disponibles,
            etiqueta = { it.nombre },
            detalle = { "${duracionLegible(it.duracionMinutos)} · ${euros(it.precioCentimos)}" },
            id = { it.id },
            seleccionados = vm.lineas.mapNotNull { it.servicioId }.toSet(),
            onCancelar = { dialogoServicios = false },
            onAceptar = { elegidos ->
                dialogoServicios = false
                vm.seleccionarServicios(elegidos, disponibles)
            },
        )
    }

    lineaEditando?.let { indice ->
        val linea = vm.lineas.getOrNull(indice)
        if (linea != null) {
            DialogoLineaServicio(
                linea = linea,
                onCancelar = { lineaEditando = null },
                onGuardar = { precioCentimos, duracionMinutos ->
                    vm.actualizarLinea(indice, precioCentimos, duracionMinutos)
                    lineaEditando = null
                },
                onQuitar = {
                    vm.quitarLinea(indice)
                    lineaEditando = null
                },
            )
        }
    }

    if (dialogoCliente) {
        // Al editar una cita ya creada no se puede dejar sin cliente.
        val opcionesCliente: List<Cliente?> =
            if (vm.esEdicion) clientes else listOf<Cliente?>(null) + clientes
        DialogoSeleccionBuscable(
            titulo = "Elegir cliente",
            opciones = opcionesCliente,
            etiqueta = { cliente -> cliente?.nombre ?: "Sin cliente" },
            detalle = { cliente ->
                cliente?.let { c ->
                    listOfNotNull(
                        c.telefono?.takeIf { it.isNotBlank() },
                        c.ubicacion?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { null }
                }
            },
            textoParaBuscar = { cliente ->
                cliente?.let { "${it.nombre} ${it.telefono.orEmpty()} ${it.ubicacion.orEmpty()}" }
                    ?: "sin cliente"
            },
            onCancelar = { dialogoCliente = false },
            onElegir = { cliente ->
                dialogoCliente = false
                vm.aplicarCliente(cliente)
            },
        )
    }

    if (dialogoFecha) {
        DialogoFecha(
            fechaInicial = vm.fecha.aFecha(),
            onCancelar = { dialogoFecha = false },
            onAceptar = {
                dialogoFecha = false
                vm.fecha = it.toEpochDay()
            },
        )
    }

    if (dialogoHora) {
        DialogoHora(
            minutosIniciales = vm.horaMinutos,
            onCancelar = { dialogoHora = false },
            onAceptar = {
                dialogoHora = false
                vm.horaMinutos = it
            },
        )
    }

    if (dialogoSolape) {
        DialogoSolape(
            solapes = solapes,
            onCancelar = { dialogoSolape = false },
            onConfirmar = {
                dialogoSolape = false
                if (vm.esEdicion && vm.serieId != null) {
                    dialogoModo = true
                } else {
                    alcance.launch {
                        vm.guardar(ModoEdicionSerie.SOLO_ESTA)
                        onVolver()
                    }
                }
            },
        )
    }

    if (dialogoModo) {
        DialogoSeleccion(
            titulo = "¿A qué citas afecta el cambio?",
            opciones = ModoEdicionSerie.entries,
            etiqueta = { modo ->
                when (modo) {
                    ModoEdicionSerie.SOLO_ESTA -> "Solo esta cita"
                    ModoEdicionSerie.ESTA_Y_SIGUIENTES -> "Esta y las siguientes"
                    ModoEdicionSerie.TODA_LA_SERIE -> "Toda la serie"
                }
            },
            onCancelar = { dialogoModo = false },
            onElegir = { modo ->
                dialogoModo = false
                alcance.launch {
                    vm.guardar(modo)
                    onVolver()
                }
            },
        )
    }

    if (dialogoBorrar) {
        DialogoSeleccion(
            titulo = "Borrar la cita",
            opciones = if (vm.serieId == null) {
                listOf(ModoBorradoSerie.SOLO_ESTA)
            } else {
                ModoBorradoSerie.entries
            },
            etiqueta = { modo ->
                when (modo) {
                    ModoBorradoSerie.SOLO_ESTA -> "Solo esta cita"
                    ModoBorradoSerie.ESTA_Y_SIGUIENTES -> "Esta y las siguientes"
                    ModoBorradoSerie.TODA_LA_SERIE -> "Toda la serie"
                }
            },
            onCancelar = { dialogoBorrar = false },
            onElegir = { modo ->
                dialogoBorrar = false
                alcance.launch {
                    vm.borrar(modo)
                    onVolver()
                }
            },
        )
    }
}

/** Una línea de servicio dentro del editor, con sus acciones de ajustar y quitar. */
@Composable
private fun FilaServicioCita(
    linea: CitaServicio,
    onEditar: () -> Unit,
    onQuitar: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = linea.nombre,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${duracionLegible(linea.duracionMinutos)} · ${euros(linea.precioCentimos)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onEditar) {
            Icon(
                Icons.Filled.Edit,
                contentDescription = "Ajustar ${linea.nombre}",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        IconButton(onClick = onQuitar) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "Quitar ${linea.nombre}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Ajusta el precio y la duración de una línea sin tocar el catálogo. */
@Composable
private fun DialogoLineaServicio(
    linea: CitaServicio,
    onCancelar: () -> Unit,
    onGuardar: (precioCentimos: Int, duracionMinutos: Int) -> Unit,
    onQuitar: () -> Unit,
) {
    var precio by remember(linea) { mutableStateOf(eurosSinSimbolo(linea.precioCentimos)) }
    var duracion by remember(linea) { mutableStateOf(linea.duracionMinutos.toString()) }
    val precioCentimos = aCentimos(precio)?.takeIf { it >= 0 }
    val duracionMinutos = duracion.toIntOrNull()?.takeIf { it in 5..600 }

    DialogoApp(
        titulo = "Ajustar servicio",
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = {
                    if (precioCentimos != null && duracionMinutos != null) {
                        onGuardar(precioCentimos, duracionMinutos)
                    }
                },
                enabled = precioCentimos != null && duracionMinutos != null,
            ) { Text("Guardar") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    ) {
        Text(
            text = linea.nombre,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            valor = precio,
            etiqueta = "Precio",
            onValorCambia = { precio = it },
            tipoTeclado = KeyboardType.Decimal,
            sufijo = "€",
        )
        Spacer(Modifier.height(10.dp))
        CampoTexto(
            valor = duracion,
            etiqueta = "Duración",
            onValorCambia = { duracion = it },
            tipoTeclado = KeyboardType.Number,
            sufijo = "min",
            soporte = "Entre 5 y 600 minutos.",
        )
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onQuitar) {
            Text(
                "Quitar este servicio",
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
