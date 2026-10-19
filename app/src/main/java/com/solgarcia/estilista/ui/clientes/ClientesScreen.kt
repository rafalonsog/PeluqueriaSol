package com.solgarcia.estilista.ui.clientes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.Cliente
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.BotonFlotanteCristal
import com.solgarcia.estilista.ui.componentes.ContenidoCristal
import com.solgarcia.estilista.ui.componentes.Medidas
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.rememberCristal
import com.solgarcia.estilista.ui.componentes.vibracionLigera
import com.solgarcia.estilista.ui.navegacion.BarraInferior
import com.solgarcia.estilista.ui.navegacion.Rutas
import com.solgarcia.estilista.ui.navegacion.SeccionPrincipal
import com.solgarcia.estilista.ui.theme.marca

@Composable
fun ClientesScreen(vm: ClientesViewModel, onNavegar: (String) -> Unit) {
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()
    val clientes by vm.clientes.collectAsStateWithLifecycle()
    val cristal = rememberCristal()

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Clientes",
                subtitulo = if (clientes.isEmpty()) null else "${clientes.size} en la ficha",
            )
        },
        floatingActionButton = {
            BotonFlotanteCristal(
                texto = "Nuevo cliente",
                icono = Icons.Filled.Add,
                onClick = { onNavegar(Rutas.editorCliente()) },
                cristal = cristal,
            )
        },
        bottomBar = { BarraInferior(SeccionPrincipal.CLIENTES) { onNavegar(it.ruta) } },
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno),
        ) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = vm::buscar,
                label = { Text("Buscar por nombre o teléfono") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = Medidas.lateral,
                        end = Medidas.lateral,
                        top = Medidas.superior,
                    ),
            )

            if (clientes.isEmpty()) {
                SinDatos(
                    if (busqueda.isBlank()) {
                        "Todavía no hay clientes.\nPulsa «Nuevo cliente» para añadir el primero."
                    } else {
                        "Ningún cliente coincide con la búsqueda."
                    },
                    icono = Icons.Filled.Person,
                )
            } else {
                ContenidoCristal(cristal) {
                    LazyColumn(
                        contentPadding = Medidas.listaConBoton,
                        verticalArrangement = Arrangement.spacedBy(Medidas.entreElementos),
                    ) {
                        items(clientes, key = { it.id }) { cliente ->
                            FilaCliente(cliente) { onNavegar(Rutas.editorCliente(cliente.id)) }
                        }
                    }
                }
            }
        }
    }
}

/** Una ficha de cliente en la lista, con su inicial en un círculo. */
@Composable
private fun FilaCliente(cliente: Cliente, onClick: () -> Unit) {
    val m = marca
    val vibrar = vibracionLigera()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // Al tocar la ficha de una clienta, vibración suave.
                vibrar()
                onClick()
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(m.platinoSuave),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cliente.nombre.trim().take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.titleMedium,
                    color = m.platino,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cliente.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                cliente.telefono?.takeIf { it.isNotBlank() }?.let { telefono ->
                    Spacer(Modifier.height(2.dp))
                    FilaIcono(Icons.Filled.Phone, telefono)
                }
                cliente.ubicacion?.takeIf { it.isNotBlank() }?.let { direccion ->
                    Spacer(Modifier.height(2.dp))
                    FilaIcono(Icons.Filled.Place, direccion)
                }
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FilaIcono(icono: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
