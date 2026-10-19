package com.solgarcia.estilista.ui.navegacion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.ui.theme.Perla
import com.solgarcia.estilista.ui.theme.Platino
import com.solgarcia.estilista.ui.theme.PlatinoClaro
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.ui.theme.tamFijo

private val ICONOS: Map<SeccionPrincipal, ImageVector> = mapOf(
    SeccionPrincipal.AGENDA to Icons.Filled.CalendarMonth,
    SeccionPrincipal.CLIENTES to Icons.Filled.People,
    SeccionPrincipal.INGRESOS to Icons.AutoMirrored.Filled.TrendingUp,
    SeccionPrincipal.GASTOS to Icons.Filled.ShoppingCart,
    SeccionPrincipal.INFORMES to Icons.Filled.BarChart,
)

@Composable
fun BarraInferior(
    actual: SeccionPrincipal,
    onIr: (SeccionPrincipal) -> Unit,
) {
    val m = marca
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
    ) {
        SeccionPrincipal.entries.forEach { seccion ->
            val elegida = seccion == actual
            NavigationBarItem(
                selected = elegida,
                onClick = { onIr(seccion) },
                icon = {
                    Icon(
                        imageVector = ICONOS.getValue(seccion),
                        contentDescription = seccion.etiqueta,
                    )
                },
                label = {
                    Text(
                        text = seccion.etiqueta,
                        // Tamaño fijo: la barra inferior tiene el hueco contado y
                        // con la letra grande las etiquetas se partían en dos.
                        fontSize = tamFijo(11.dp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = if (m.esOscuro) PlatinoClaro else MaterialTheme.colorScheme.primary,
                    selectedTextColor = if (m.esOscuro) PlatinoClaro else MaterialTheme.colorScheme.primary,
                    indicatorColor = if (m.esOscuro) Platino.copy(alpha = 0.22f) else Perla,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
