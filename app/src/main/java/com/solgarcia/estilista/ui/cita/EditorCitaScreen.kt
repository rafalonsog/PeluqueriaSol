package com.solgarcia.estilista.ui.cita

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.datos.ModoBorradoSerie
import com.solgarcia.estilista.datos.ModoEdicionSerie
import com.solgarcia.estilista.datos.Servicio
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.CampoDireccion
import com.solgarcia.estilista.ui.componentes.CampoSelector
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoFecha
import com.solgarcia.estilista.ui.componentes.DialogoHora
import com.solgarcia.estilista.ui.componentes.DialogoSeleccion
import com.solgarcia.estilista.ui.componentes.DialogoSeleccionBuscable
import com.solgarcia.estilista.ui.componentes.IconoCliente
import com.solgarcia.estilista.ui.componentes.IconoFecha
import com.solgarcia.estilista.ui.componentes.IconoHora
import com.solgarcia.estilista.ui.componentes.IconoUbicacion
import com.solgarcia.estilista.ui.componentes.TituloSeccion
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.minutosAHora
import kotlinx.coroutines.launch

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
    var dialogoServicio by remember { mutableStateOf(false) }
    var dialogoFecha by remember { mutableStateOf(false) }
    var dialogoHora by remember { mutableStateOf(false) }
    var dialogoModo by remember { mutableStateOf(false) }
    var dialogoBorrar by remember { mutableStateOf(false) }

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
            TituloSeccion("Servicio")
            CampoSelector(
                etiqueta = "Servicio",
                valor = vm.tituloServicio.ifBlank { "Sin especificar" },
                icono = Icons.Filled.ContentCut,
                onClick = { dialogoServicio = true },
            )
            if (!vm.esEdicion) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { vm.quitarServicio() }) { Text("Quitar servicio") }
                }
            }

            TituloSeccion("Cliente")
            CampoSelector(
                etiqueta = "Cliente",
                valor = nombreCliente ?: "Sin cliente",
                icono = IconoCliente,
                onClick = { dialogoCliente = true },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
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
                    modifier = Modifier.weight(1f),
                    textoAccion = null,
                )
                CampoSelector(
                    etiqueta = "Hora",
                    valor = minutosAHora(vm.horaMinutos),
                    icono = IconoHora,
                    onClick = { dialogoHora = true },
                    modifier = Modifier.weight(1f),
                    textoAccion = null,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    valor = vm.duracionTexto,
                    etiqueta = "Duración",
                    onValorCambia = { vm.duracionTexto = it },
                    tipoTeclado = KeyboardType.Number,
                    sufijo = "min",
                    modifier = Modifier.weight(1f),
                )
                CampoTexto(
                    valor = vm.importeTexto,
                    etiqueta = "Importe",
                    onValorCambia = { vm.importeTexto = it },
                    tipoTeclado = KeyboardType.Decimal,
                    sufijo = "€",
                    modifier = Modifier.weight(1f),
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
                    // Al confirmar que se ha creado o guardado la cita.
                    vibrar()
                    if (vm.esEdicion && vm.serieId != null) {
                        dialogoModo = true
                    } else {
                        alcance.launch {
                            vm.guardar(ModoEdicionSerie.SOLO_ESTA)
                            onVolver()
                        }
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
            Spacer(Modifier.height(24.dp))
        }
    }

    if (dialogoServicio) {
        val disponibles: List<Servicio?> = servicios.filter { it.activo }
        DialogoSeleccion(
            titulo = "Elegir servicio",
            // Al editar una cita ya creada no se puede dejar sin servicio.
            opciones = if (vm.esEdicion) {
                disponibles
            } else {
                listOf<Servicio?>(null) + disponibles
            },
            etiqueta = { servicio ->
                servicio?.let { "${it.nombre} · ${euros(it.precioCentimos)} · ${it.duracionMinutos} min" }
                    ?: "Sin servicio"
            },
            onCancelar = { dialogoServicio = false },
            onElegir = { servicio ->
                dialogoServicio = false
                if (servicio == null) vm.quitarServicio() else vm.aplicarServicio(servicio)
            },
        )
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
