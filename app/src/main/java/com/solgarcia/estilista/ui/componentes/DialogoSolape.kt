package com.solgarcia.estilista.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.datos.Solape
import com.solgarcia.estilista.datos.TipoSolape
import com.solgarcia.estilista.util.minutosAHora

/**
 * Aviso que aparece antes de guardar una cita o actividad cuando se cruza con
 * otras entradas de ese día. Se puede cancelar o guardar igualmente.
 */
@Composable
fun DialogoSolape(
    solapes: List<Solape>,
    onCancelar: () -> Unit,
    onConfirmar: () -> Unit,
) {
    DialogoApp(
        titulo = if (solapes.size == 1) {
            "Se solapa con otra cita o actividad"
        } else {
            "Se solapa con otras citas o actividades"
        },
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(onClick = onConfirmar) { Text("Guardar igualmente") }
        },
        botonSecundario = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        },
    ) {
        Text(
            text = "En ese horario ya tienes:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        solapes.forEach { solape ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (solape.tipo == TipoSolape.ACTIVIDAD) {
                    colorActividad()
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.14f),
                ) {
                    Icon(
                        imageVector = if (solape.tipo == TipoSolape.ACTIVIDAD) {
                            Icons.Filled.Event
                        } else {
                            Icons.Filled.ContentCut
                        },
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${solape.tipo.etiqueta} · ${solape.titulo}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = textoHora(solape),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Puedes guardarla igualmente, aunque las entradas se solaparán.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun textoHora(solape: Solape): String =
    if (solape.todoElDia) {
        "Todo el día"
    } else {
        "${minutosAHora(solape.inicioMinutos)} – ${minutosAHora(solape.finMinutos)}"
    }
