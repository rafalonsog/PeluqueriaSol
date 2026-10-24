package com.solgarcia.estilista.ui.servicios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.Servicio
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.BotonFlotanteCristal
import com.solgarcia.estilista.ui.componentes.ContenidoCristal
import com.solgarcia.estilista.ui.componentes.CampoTexto
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.DialogoConfirmacion
import com.solgarcia.estilista.ui.componentes.Medidas
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.rememberCristal
import com.solgarcia.estilista.ui.componentes.vibracionLigera
import com.solgarcia.estilista.ui.componentes.vibracionNormal
import com.solgarcia.estilista.ui.componentes.vibracionLigera
import com.solgarcia.estilista.util.aCentimos
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.eurosSinSimbolo
import kotlinx.coroutines.launch

@Composable
fun ServiciosScreen(onVolver: () -> Unit, vm: ServiciosViewModel) {
    val servicios by vm.servicios.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var enEdicion by remember { mutableStateOf<Servicio?>(null) }
    var crearNuevo by remember { mutableStateOf(false) }
    var aBorrar by remember { mutableStateOf<Servicio?>(null) }
    val vibrar = vibracionLigera()
    val cristal = rememberCristal()

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Catálogo de servicios",
                subtitulo = if (servicios.isEmpty()) null else "${servicios.size} servicios",
                onVolver = onVolver,
            )
        },
        floatingActionButton = {
            BotonFlotanteCristal(
                texto = "Nuevo servicio",
                icono = Icons.Filled.Add,
                onClick = { crearNuevo = true },
                cristal = cristal,
            )
        },
    ) { relleno ->
        if (servicios.isEmpty()) {
            Column(modifier = Modifier.padding(relleno)) {
                SinDatos("Todavía no hay servicios en el catálogo.")
            }
        } else {
            ContenidoCristal(cristal) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(relleno),
                    contentPadding = Medidas.listaConBoton,
                    verticalArrangement = Arrangement.spacedBy(Medidas.entreElementos),
                ) {
                    items(servicios, key = { it.id }) { servicio ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    // Al tocar la tarjeta de un servicio, vibración suave.
                                    vibrar()
                                    enEdicion = servicio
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
                                        text = servicio.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${euros(servicio.precioCentimos)} · ${servicio.duracionMinutos} min",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!servicio.activo) {
                                    Text(
                                        text = "Inactivo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val paraEditar = enEdicion
    if (paraEditar != null || crearNuevo) {
        DialogoServicio(
            servicio = paraEditar,
            onCancelar = {
                enEdicion = null
                crearNuevo = false
            },
            onGuardar = { servicio ->
                alcance.launch {
                    vm.guardar(servicio)
                    enEdicion = null
                    crearNuevo = false
                }
            },
            onBorrar = if (paraEditar != null && paraEditar.id != 0L) {
                { aBorrar = paraEditar }
            } else {
                null
            },
        )
    }

    aBorrar?.let { servicio ->
        DialogoConfirmacion(
            titulo = "Borrar el servicio",
            mensaje = "El servicio saldrá del catálogo. Las citas que ya lo usan no cambian.",
            textoAceptar = "Borrar",
            onCancelar = { aBorrar = null },
            onAceptar = {
                aBorrar = null
                enEdicion = null
                alcance.launch { vm.borrar(servicio) }
            },
        )
    }
}

@Composable
private fun DialogoServicio(
    servicio: Servicio?,
    onCancelar: () -> Unit,
    onGuardar: (Servicio) -> Unit,
    onBorrar: (() -> Unit)?,
) {
    var nombre by remember { mutableStateOf(servicio?.nombre.orEmpty()) }
    var precio by remember {
        mutableStateOf(servicio?.let { eurosSinSimbolo(it.precioCentimos) }.orEmpty())
    }
    var duracion by remember { mutableStateOf((servicio?.duracionMinutos ?: 45).toString()) }
    var activo by remember { mutableStateOf(servicio?.activo ?: true) }
    val vibrar = vibracionNormal()

    DialogoApp(
        titulo = if (servicio == null) "Nuevo servicio" else "Editar servicio",
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = {
                    // Al confirmar que se ha creado o guardado el servicio.
                    vibrar()
                    onGuardar(
                        (servicio ?: Servicio(nombre = "")).copy(
                            nombre = nombre.trim(),
                            precioCentimos = aCentimos(precio) ?: 0,
                            duracionMinutos = duracion.toIntOrNull()?.coerceIn(5, 600) ?: 45,
                            activo = activo,
                        )
                    )
                },
                enabled = nombre.isNotBlank(),
            ) { Text("Guardar") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    ) {
        CampoTexto(
            valor = nombre,
            etiqueta = "Nombre",
            onValorCambia = { nombre = it },
        )
        Spacer(Modifier.height(10.dp))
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
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Disponible en el catálogo",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            Switch(checked = activo, onCheckedChange = { activo = it })
        }
        if (onBorrar != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onBorrar) {
                Text("Borrar este servicio", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
