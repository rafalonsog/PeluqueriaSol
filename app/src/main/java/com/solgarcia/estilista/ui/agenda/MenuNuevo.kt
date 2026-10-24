package com.solgarcia.estilista.ui.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Event
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.solgarcia.estilista.ui.componentes.BotonFlotanteCristal
import com.solgarcia.estilista.ui.componentes.CristalController

/**
 * Botón «Nuevo» con dos opciones justo encima, una sobre otra: cita de trabajo
 * u otra actividad. El botón principal no se mueve; las opciones crecen hacia
 * arriba cuando se abre el menú.
 */
@Composable
fun MenuNuevo(
    abierto: Boolean,
    onAlternar: () -> Unit,
    onCitaTrabajo: () -> Unit,
    onActividad: () -> Unit,
    cristal: CristalController,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (abierto) {
            BotonFlotanteCristal(
                texto = "Cita de trabajo",
                icono = Icons.Filled.ContentCut,
                onClick = onCitaTrabajo,
                cristal = cristal,
            )
            BotonFlotanteCristal(
                texto = "Otra actividad",
                icono = Icons.Filled.Event,
                onClick = onActividad,
                cristal = cristal,
            )
        }
        BotonFlotanteCristal(
            texto = if (abierto) "Cerrar" else "Nuevo",
            icono = if (abierto) Icons.Filled.Close else Icons.Filled.Add,
            onClick = onAlternar,
            cristal = cristal,
        )
    }
}
