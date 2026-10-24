package com.solgarcia.estilista.ui.actividad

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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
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
import com.solgarcia.estilista.datos.Solape
import com.solgarcia.estilista.modelo.CategoriaActividad
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.CampoDireccion
import com.solgarcia.estilista.ui.componentes.CampoSelector
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.DialogoFecha
import com.solgarcia.estilista.ui.componentes.DialogoHora
import com.solgarcia.estilista.ui.componentes.DialogoSeleccion
import com.solgarcia.estilista.ui.componentes.DialogoSolape
import com.solgarcia.estilista.ui.componentes.IconoUbicacion
import com.solgarcia.estilista.ui.componentes.TituloSeccion
import com.solgarcia.estilista.ui.componentes.iconoActividad
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.minutosAHora
import kotlinx.coroutines.launch

/** Pantalla para crear o editar una actividad personal. */
@Composable
fun EditorActividadScreen(
    vm: EditorActividadViewModel,
    actividadId: Long,
    fechaArg: Long,
    onVolver: () -> Unit,
) {
    LaunchedEffect(Unit) { vm.cargar(actividadId, fechaArg) }

    val alcance = rememberCoroutineScope()
    val vibrar = vibracionNormal()

    var dialogoCategoria by remember { mutableStateOf(false) }
    var dialogoFecha by remember { mutableStateOf(false) }
    var dialogoHora by remember { mutableStateOf(false) }
    var dialogoBorrar by remember { mutableStateOf(false) }
    var solapes by remember { mutableStateOf(emptyList<Solape>()) }
    var dialogoSolape by remember { mutableStateOf(false) }
    var comprobandoSolapes by remember { mutableStateOf(false) }

    val subtitulo = vm.fecha.aFecha().format(FORMATO_FECHA_CORTA) +
        " · " + if (vm.todoElDia) "Todo el día" else minutosAHora(vm.horaMinutos)

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = if (vm.esEdicion) "Editar actividad" else "Nueva actividad",
                subtitulo = subtitulo,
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
            TituloSeccion("Actividad")
            CampoTexto(
                valor = vm.titulo,
                etiqueta = "Título",
                onValorCambia = { vm.titulo = it },
            )

            Spacer(Modifier.height(10.dp))
            CampoSelector(
                etiqueta = "Categoría",
                valor = vm.categoria.etiqueta,
                icono = iconoActividad(vm.categoria),
                onClick = { dialogoCategoria = true },
            )

            TituloSeccion("Cuándo")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoSelector(
                    etiqueta = "Fecha",
                    valor = vm.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                    icono = Icons.Filled.CalendarMonth,
                    onClick = { dialogoFecha = true },
                    // La fecha es más larga que la hora: se lleva un poco más
                    // de ancho para que ambas quepan con la letra grande.
                    modifier = Modifier.weight(1.2f),
                    textoAccion = null,
                    ajustarTexto = true,
                )
                if (!vm.todoElDia) {
                    CampoSelector(
                        etiqueta = "Hora",
                        valor = minutosAHora(vm.horaMinutos),
                        icono = Icons.Filled.AccessTime,
                        onClick = { dialogoHora = true },
                        modifier = Modifier.weight(0.8f),
                        textoAccion = null,
                        ajustarTexto = true,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Todo el día", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Sin hora concreta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = vm.todoElDia,
                        onCheckedChange = { vm.todoElDia = it },
                    )
                }
            }

            if (!vm.todoElDia) {
                Spacer(Modifier.height(10.dp))
                CampoTexto(
                    valor = vm.duracionTexto,
                    etiqueta = "Duración",
                    onValorCambia = { vm.duracionTexto = it },
                    tipoTeclado = KeyboardType.Number,
                    sufijo = "min",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            TituloSeccion("Dónde", icono = IconoUbicacion)
            CampoDireccion(
                valor = vm.ubicacion,
                etiqueta = "Lugar (opcional)",
                onValorCambia = { vm.ubicacion = it },
                icono = IconoUbicacion,
                soporte = "Calle, número, piso…",
            )

            TituloSeccion("Notas")
            CampoTexto(
                valor = vm.notas,
                etiqueta = "Notas",
                onValorCambia = { vm.notas = it },
                lineas = 3,
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (!comprobandoSolapes) {
                        comprobandoSolapes = true
                        vibrar()
                        alcance.launch {
                            try {
                                val encontrados = vm.solapes()
                                if (encontrados.isNotEmpty()) {
                                    solapes = encontrados
                                    dialogoSolape = true
                                } else {
                                    vm.guardar()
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

    if (dialogoCategoria) {
        DialogoSeleccion(
            titulo = "Categoría",
            opciones = CategoriaActividad.entries,
            etiqueta = { it.etiqueta },
            onCancelar = { dialogoCategoria = false },
            onElegir = { categoria ->
                dialogoCategoria = false
                vm.categoria = categoria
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
                alcance.launch {
                    vm.guardar()
                    onVolver()
                }
            },
        )
    }

    if (dialogoBorrar) {
        DialogoApp(
            titulo = "Borrar la actividad",
            onCerrar = { dialogoBorrar = false },
            botonPrincipal = {
                TextButton(onClick = {
                    dialogoBorrar = false
                    alcance.launch {
                        vm.borrar()
                        onVolver()
                    }
                }) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
            },
            botonSecundario = {
                TextButton(onClick = { dialogoBorrar = false }) { Text("Cancelar") }
            },
        ) {
            Text(
                text = "Esta actividad se borrará y no se podrá recuperar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
