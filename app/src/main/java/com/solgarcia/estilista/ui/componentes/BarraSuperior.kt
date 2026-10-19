package com.solgarcia.estilista.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.ui.theme.tamFijo

/**
 * Cabecera común de todas las pantallas. Va en el azul de la marca en modo
 * claro y en un azul más claro que el fondo en modo oscuro, con el título
 * en platino. Es lo que le da el aire de la marca a toda la aplicación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    subtitulo: String? = null,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
) {
    val m = marca
    TopAppBar(
        title = {
            Column {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge,
                    // Tamaño fijo: con la letra grande el título se cortaba
                    // ("Sol García E...").
                    fontSize = tamFijo(20.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitulo != null) {
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = tamFijo(13.dp),
                        color = m.textoBarra.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                    )
                }
            }
        },
        actions = acciones,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = m.barra,
            titleContentColor = m.textoBarra,
            navigationIconContentColor = m.textoBarra,
            actionIconContentColor = m.textoBarra,
        ),
        expandedHeight = if (subtitulo == null) 56.dp else 68.dp,
    )
}
