package com.solgarcia.estilista.ui.actividad

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.FilaDato
import com.solgarcia.estilista.ui.componentes.colorActividad
import com.solgarcia.estilista.ui.componentes.iconoActividad
import com.solgarcia.estilista.ui.componentes.vibracionLigera
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.abrirEnMapa
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.minutosAHora

/** Hoja inferior con los datos de una actividad y las acciones de editar o borrar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaActividad(
    actividad: Actividad,
    onCerrar: () -> Unit,
    onEditar: () -> Unit,
    onBorrar: () -> Unit,
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val contexto = LocalContext.current
    val color = colorActividad()
    val vibrar = vibracionLigera()
    var dialogoBorrar by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = estadoHoja) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = actividad.titulo,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = if (actividad.todoElDia) {
                            "Todo el día"
                        } else {
                            val hora = actividad.horaMinutos?.let { minutosAHora(it) }.orEmpty()
                            val duracion = actividad.duracionMinutos?.let { " · $it min" }.orEmpty()
                            hora + duracion
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = color.copy(alpha = 0.16f),
                ) {
                    Icon(
                        imageVector = iconoActividad(actividad.categoria),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            FilaDato(
                etiqueta = "Fecha",
                valor = actividad.fecha.aFecha().format(FORMATO_FECHA_CORTA),
            )
            FilaDato(
                etiqueta = "Categoría",
                valor = actividad.categoria.etiqueta,
            )
            actividad.ubicacion?.takeIf { it.isNotBlank() }?.let { lugar ->
                FilaDato(
                    etiqueta = "Lugar",
                    valor = lugar,
                    alPulsar = { abrirEnMapa(contexto, lugar) },
                )
            }
            actividad.notas?.takeIf { it.isNotBlank() }?.let { nota ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Notas",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = nota,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    vibrar()
                    onEditar()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Editar")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = { dialogoBorrar = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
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

    if (dialogoBorrar) {
        DialogoApp(
            titulo = "Borrar la actividad",
            onCerrar = { dialogoBorrar = false },
            botonPrincipal = {
                TextButton(onClick = {
                    dialogoBorrar = false
                    onBorrar()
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
