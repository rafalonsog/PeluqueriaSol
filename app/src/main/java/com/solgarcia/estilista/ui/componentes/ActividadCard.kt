package com.solgarcia.estilista.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.modelo.CategoriaActividad
import com.solgarcia.estilista.ui.theme.Teal
import com.solgarcia.estilista.ui.theme.TealClaro
import com.solgarcia.estilista.ui.theme.TealOscuro
import com.solgarcia.estilista.ui.theme.TealSuave
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.util.minutosAHora

/** Color propio de las actividades, distinto de los colores de estado de las citas. */
@Composable
fun colorActividad(): Color = if (marca.esOscuro) TealClaro else Teal

/** Icono que representa cada categoría de actividad. */
fun iconoActividad(categoria: CategoriaActividad): ImageVector = when (categoria) {
    CategoriaActividad.SALUD -> Icons.Filled.MedicalServices
    CategoriaActividad.PERSONAL -> Icons.Filled.Person
    CategoriaActividad.RECADOS -> Icons.Filled.ShoppingCart
    CategoriaActividad.FORMACION -> Icons.Filled.School
    CategoriaActividad.OTRA -> Icons.Filled.Event
}

/** Hora que se enseña en la tarjeta: la de inicio o «Todo el día». */
fun horaActividad(actividad: Actividad): String =
    if (actividad.todoElDia) "Todo el día"
    else actividad.horaMinutos?.let { minutosAHora(it) }.orEmpty()

/**
 * Tarjeta de una actividad personal. Se distingue de la cita de trabajo por el
 * color, el icono y porque no enseña importe ni estado de cobro.
 */
@Composable
fun TarjetaActividad(
    actividad: Actividad,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vibrar = vibracionLigera()
    val color = colorActividad()
    val fondo = if (marca.esOscuro) TealOscuro else TealSuave
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                vibrar()
                onClick()
            },
        colors = CardDefaults.cardColors(containerColor = fondo),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 0.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(color)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        iconoActividad(actividad.categoria),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = horaActividad(actividad),
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = actividad.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pastilla(actividad.categoria.etiqueta)
                    if (!actividad.todoElDia && actividad.duracionMinutos != null) {
                        Spacer(Modifier.width(6.dp))
                        Pastilla("${actividad.duracionMinutos} min")
                    }
                }
                actividad.ubicacion?.takeIf { it.isNotBlank() }?.let { sitio ->
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = sitio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                actividad.notas?.takeIf { it.isNotBlank() }?.let { nota ->
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = nota,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
