package com.solgarcia.estilista.ui.componentes

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.ui.theme.Blanco
import com.solgarcia.estilista.ui.theme.PlatinoClaro
import com.solgarcia.estilista.ui.theme.Transparente
import com.solgarcia.estilista.ui.theme.EstadoAtrasado
import com.solgarcia.estilista.ui.theme.EstadoAtrasadoOscuro
import com.solgarcia.estilista.ui.theme.EstadoCancelado
import com.solgarcia.estilista.ui.theme.EstadoCanceladoOscuro
import com.solgarcia.estilista.ui.theme.EstadoCobrado
import com.solgarcia.estilista.ui.theme.EstadoCobradoOscuro
import com.solgarcia.estilista.ui.theme.EstadoPendiente
import com.solgarcia.estilista.ui.theme.EstadoPendienteOscuro
import com.solgarcia.estilista.ui.theme.EstadoPorCobrar
import com.solgarcia.estilista.ui.theme.EstadoPorCobrarOscuro
import com.solgarcia.estilista.ui.theme.LetraEstadoAtrasado
import com.solgarcia.estilista.ui.theme.LetraEstadoAtrasadoOscuro
import com.solgarcia.estilista.ui.theme.LetraEstadoCancelado
import com.solgarcia.estilista.ui.theme.LetraEstadoCanceladoOscuro
import com.solgarcia.estilista.ui.theme.LetraEstadoCobrado
import com.solgarcia.estilista.ui.theme.LetraEstadoCobradoOscuro
import com.solgarcia.estilista.ui.theme.LetraEstadoPendiente
import com.solgarcia.estilista.ui.theme.LetraEstadoPendienteOscuro
import com.solgarcia.estilista.ui.theme.LetraEstadoPorCobrar
import com.solgarcia.estilista.ui.theme.LetraEstadoPorCobrarOscuro
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.ui.theme.tamFijo
import com.solgarcia.estilista.util.buscarDirecciones
import com.solgarcia.estilista.util.duracionLegible
import com.solgarcia.estilista.util.eurosSinSimbolo
import com.solgarcia.estilista.util.hoyEpoch
import com.solgarcia.estilista.util.tienePermisoUbicacion
import com.solgarcia.estilista.util.minutosAHora
import com.solgarcia.estilista.util.minutosAhora
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay

/** Color con el que se pinta cada estado, adaptado al modo claro u oscuro. */
@Composable
fun colorDeEstado(estado: EstadoCita, atrasada: Boolean = false): Color {
    val oscuro = marca.esOscuro
    if (atrasada) return if (oscuro) EstadoAtrasadoOscuro else EstadoAtrasado
    return when (estado) {
        EstadoCita.PENDIENTE_REALIZAR -> if (oscuro) EstadoPendienteOscuro else EstadoPendiente
        EstadoCita.PENDIENTE_PAGO -> if (oscuro) EstadoPorCobrarOscuro else EstadoPorCobrar
        EstadoCita.PAGADO -> if (oscuro) EstadoCobradoOscuro else EstadoCobrado
        EstadoCita.CANCELADO -> if (oscuro) EstadoCanceladoOscuro else EstadoCancelado
    }
}

/** Color de la letra que va encima del color de cada estado. */
@Composable
fun textoDeEstado(estado: EstadoCita, atrasada: Boolean = false): Color {
    val oscuro = marca.esOscuro
    if (atrasada) {
        return if (oscuro) LetraEstadoAtrasadoOscuro else LetraEstadoAtrasado
    }
    return when (estado) {
        EstadoCita.PENDIENTE_REALIZAR ->
            if (oscuro) LetraEstadoPendienteOscuro else LetraEstadoPendiente
        EstadoCita.PENDIENTE_PAGO ->
            if (oscuro) LetraEstadoPorCobrarOscuro else LetraEstadoPorCobrar
        EstadoCita.PAGADO -> if (oscuro) LetraEstadoCobradoOscuro else LetraEstadoCobrado
        EstadoCita.CANCELADO -> if (oscuro) LetraEstadoCanceladoOscuro else LetraEstadoCancelado
    }
}

/**
 * Minutos que han pasado desde medianoche. Se va refrescando solo, para que las
 * citas que se quedan atrás se pongan en rojo sin tener que cerrar la pantalla.
 */
@Composable
fun minutosDeAhora(): Int {
    fun leerlo(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

    var minutos by remember { mutableIntStateOf(leerlo()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000)
            minutos = leerlo()
        }
    }
    return minutos
}

/**
 * ¿La cita se ha quedado atrás? Es decir: ya ha terminado (su hora más su
 * duración) o es de un día anterior, y todavía sigue en «Pendiente».
 */
@Composable
fun citaAtrasada(cita: Cita): Boolean {
    if (cita.estado != EstadoCita.PENDIENTE_REALIZAR) return false
    val minutos = minutosDeAhora()
    val hoy = hoyEpoch()
    return if (cita.fecha < hoy) {
        true
    } else {
        cita.fecha == hoy && cita.horaMinutos + cita.duracionMinutos <= minutos
    }
}

/**
 * ¿La cita todavía no ha empezado? Se compara con su hora de inicio, no con el
 * final: sirve para avisar antes de cobrarla o dejarla sin pagar por adelantado.
 */
fun citaEnFuturo(
    cita: Cita,
    hoy: Long = hoyEpoch(),
    minutos: Int = minutosAhora(),
): Boolean = cita.fecha > hoy || (cita.fecha == hoy && cita.horaMinutos > minutos)

/**
 * Pastilla con el estado de la cita, pintada con el color lleno del estado
 * para que se vea de un vistazo.
 */
@Composable
fun EtiquetaEstado(estado: EstadoCita, modifier: Modifier = Modifier, atrasada: Boolean = false) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = colorDeEstado(estado, atrasada),
        contentColor = textoDeEstado(estado, atrasada),
    ) {
        Text(
            text = estado.etiqueta,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Pastilla neutra, para duraciones, direcciones y otros datos cortos. */
@Composable
fun Pastilla(
    texto: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tarjeta con la que se muestra una cita en la agenda o en un listado.
 * La franja de la izquierda lleva el color del estado.
 */
@Composable
fun TarjetaCita(
    cita: Cita,
    nombreCliente: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val atrasada = citaAtrasada(cita)
    val color = colorDeEstado(cita.estado, atrasada)
    val vibrar = vibracionLigera()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                // Al tocar la tarjeta de una cita, vibración suave.
                vibrar()
                onClick()
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(color)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = minutosAHora(cita.horaMinutos),
                            style = MaterialTheme.typography.titleMedium,
                            color = color,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = cita.tituloServicio,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = nombreCliente ?: "Sin cliente asignado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    ubicacionMostrada(cita)?.let { sitio ->
                        Spacer(Modifier.height(2.dp))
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
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EtiquetaEstado(cita.estado, atrasada = atrasada)
                        Spacer(Modifier.width(6.dp))
                        Pastilla(duracionLegible(cita.duracionMinutos))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = importeMostrado(cita),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Sitio donde se celebra la cita, ya resuelto para enseñarlo. */
fun ubicacionMostrada(cita: Cita): String? =
    if (cita.enCasa) "En mi casa" else cita.ubicacion?.takeIf { it.isNotBlank() }

/** Importe que se enseña en la tarjeta según el estado de la cita. */
fun importeMostrado(cita: Cita): String = when (cita.estado) {
    EstadoCita.PAGADO -> "${eurosSinSimbolo(cita.importeCobradoCentimos ?: 0)} €"
    EstadoCita.CANCELADO -> "—"
    else -> "${eurosSinSimbolo(cita.importePrevistoCentimos)} €"
}

/**
 * Tamaño de la cifra de las tarjetas de resumen.
 *
 * Es el **mismo para todas las tarjetas de una fila**, para que se vean
 * iguales, y se calcula con el ancho que hay para que el importe más largo
 * quepa sin cortarse (en las tarjetas estrechas de la agenda solo caben unas
 * pocas letras).
 */
fun tamCifraDeResumen(valores: List<String>, anchoUtil: Dp? = null): Dp {
    val masLargo = valores.maxOfOrNull { it.length } ?: 0
    val porLongitud = when {
        masLargo <= 6 -> 24.dp
        masLargo <= 8 -> 20.dp
        masLargo <= 11 -> 17.dp
        else -> 15.dp
    }
    if (anchoUtil == null || masLargo == 0) return porLongitud
    // Una letra ocupa de media unas 0,6 em del tamaño de la letra: así el
    // importe más largo de la fila cabe entero.
    val porAncho = anchoUtil / (masLargo * 0.6f)
    return minOf(porLongitud, porAncho).coerceAtLeast(12.dp)
}

/**
 * Texto de una fecha que se ajusta al hueco que tiene: crece con la letra del
 * móvil, pero nunca se corta ni se sale de su recuadro (si no cabe entero en
 * una línea, se hace un poco más pequeño).
 */
@Composable
fun TextoDeFecha(
    texto: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    peso: FontWeight = FontWeight.Normal,
    alineacion: TextAlign = TextAlign.Center,
) {
    BoxWithConstraints(modifier = modifier) {
        val escala = LocalDensity.current.fontScale
        val porLetra = 18.dp * escala
        val porAncho = maxWidth / (texto.length * 0.6f)
        val tam = minOf(porLetra, porAncho).coerceAtLeast(11.dp)
        Text(
            text = texto,
            style = MaterialTheme.typography.titleMedium,
            fontSize = tamFijo(tam),
            // El alto de línea va con la letra de la fecha (si no, al agrandar
            // la letra del móvil se cuela un hueco grande encima y debajo).
            lineHeight = tamFijo(tam * 1.2f),
            fontWeight = peso,
            color = color,
            // Centrada en su recuadro: es lo que se ve en las tarjetas de día
            // y de mes.
            textAlign = alineacion,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Tarjeta con una cifra destacada, para los resúmenes de arriba. */
@Composable
fun TarjetaDato(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    rellena: Boolean = false,
    tamCifra: Dp? = null,
) {
    BoxWithConstraints(modifier = modifier) {
        // El tamaño de la cifra lo pone la fila (para que todas las tarjetas de
        // un resumen se vean iguales); si no, se calcula con la cifra.
        val tam = tamCifra ?: when {
            valor.length <= 6 -> 24.dp
            valor.length <= 8 -> 20.dp
            valor.length <= 11 -> 17.dp
            else -> 15.dp
        }
        Card(
            modifier = Modifier
                .then(if (rellena) Modifier.fillMaxWidth() else Modifier.fillMaxWidth()),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = titulo.uppercase(),
                    style = com.solgarcia.estilista.ui.theme.EstiloEtiquetaCifra,
                    // Tamaño fijo: las tarjetas de resumen tienen el ancho contado y
                    // con la letra grande los títulos se cortaban ("COBRA").
                    fontSize = tamFijo(11.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = valor,
                    style = com.solgarcia.estilista.ui.theme.EstiloCifraGrande,
                    fontSize = tamFijo(tam),
                    color = color ?: MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Tarjeta con degradado, para el dato más importante de la pantalla. */
@Composable
fun TarjetaDestacada(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    detalle: String? = null,
) {
    val m = marca
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Transparente),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(m.degradadoInicio, m.degradadoFin)))
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column {
                Text(
                    text = titulo.uppercase(),
                    style = com.solgarcia.estilista.ui.theme.EstiloEtiquetaCifra,
                    color = Blanco.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = valor,
                    style = com.solgarcia.estilista.ui.theme.EstiloCifraGrande,
                    color = Blanco,
                )
                if (detalle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = detalle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PlatinoClaro,
                    )
                }
            }
        }
    }
}

/**
 * Título de sección, con una rayita de color al lado.
 *
 * La rayita sale por defecto del color de la marca, pero se puede poner del
 * color que corresponda a lo que se está contando (por ejemplo, del mismo azul
 * que las barras de «Por servicio»).
 */
@Composable
fun TituloSeccion(
    texto: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    color: Color? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(50))
                .background(color ?: marca.platino)
        )
        Spacer(Modifier.width(8.dp))
        if (icono != null) {
            Icon(
                icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = texto.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Una opción grande y pulsable dentro de un [DialogoApp].
 * Se usa cuando hay que elegir entre varias acciones, como al borrar una cita
 * repetida («solo esta», «esta y las siguientes», «toda la serie»).
 */
@Composable
fun OpcionDialogo(
    texto: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    val vibrar = vibracionLigera()
    Surface(
        onClick = {
            // Al elegir una opción de una lista, vibración suave.
            vibrar()
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = color,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

/**
 * Ventana de diálogo común de la aplicación.
 *
 * Todas las ventanas (elegir cliente, nuevo gasto, confirmar un borrado…)
 * salen de aquí, así que comparten el mismo fondo, las mismas esquinas, el
 * mismo título con la rayita platino y los mismos botones. Si algún día hay
 * que cambiar el aspecto de los diálogos, se cambia solo en este sitio.
 *
 * @param titulo Texto de la cabecera.
 * @param onCerrar Qué hacer al tocar fuera de la ventana o al pulsar «atrás».
 * @param botonPrincipal Botón de la derecha (el que confirma).
 * @param botonSecundario Botón de la izquierda (normalmente «Cancelar»).
 * @param desplazable Si el contenido es un formulario largo, se desplaza
 *   dentro de la ventana. Se desactiva cuando el contenido ya trae su propia
 *   lista con desplazamiento (no se pueden anidar dos).
 * @param anchoCompleto Si la ventana puede ocupar casi todo el ancho de la
 *   pantalla. Se usa en el calendario, que necesita más sitio que el ancho
 *   habitual de un diálogo.
 * @param rellenoHorizontal Margen interior izquierdo y derecho del contenido.
 * @param contenido Cuerpo de la ventana.
 */
@Composable
fun DialogoApp(
    titulo: String,
    onCerrar: () -> Unit,
    botonPrincipal: @Composable RowScope.() -> Unit,
    botonSecundario: (@Composable RowScope.() -> Unit)? = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    desplazable: Boolean = true,
    anchoCompleto: Boolean = false,
    rellenoHorizontal: Dp = 20.dp,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onCerrar,
        properties = if (anchoCompleto) {
            DialogProperties(usePlatformDefaultWidth = false)
        } else {
            DialogProperties()
        },
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .then(
                        if (anchoCompleto) {
                            Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                        } else {
                            Modifier.fillMaxWidth()
                        }
                    )
                    .padding(horizontal = if (anchoCompleto) 8.dp else 0.dp)
                    .sonidoAlTocar(),
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = rellenoHorizontal,
                        end = rellenoHorizontal,
                        top = 18.dp,
                        bottom = 10.dp,
                    )
                ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(marca.platino)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(16.dp))
                // Si el contenido es muy alto (un formulario largo), se puede
                // desplazar dentro de la ventana en vez de salirse de la pantalla.
                if (desplazable) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        content = contenido,
                    )
                } else {
                    Column(content = contenido)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    botonSecundario?.invoke(this)
                    botonPrincipal()
                }
                }
            }
        }
    }
}

@Composable
fun FilaDato(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    colorValor: Color = MaterialTheme.colorScheme.onSurface,
    destacada: Boolean = false,
    alPulsar: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (alPulsar == null) Modifier
                else Modifier.clickable(onClick = alPulsar)
            )
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiqueta,
            style = if (destacada) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Margen pequeño entre la etiqueta y el valor.
        Spacer(Modifier.width(10.dp))
        Row(
            // El valor se queda con todo el ancho que deja la etiqueta. Así
            // una dirección larga aprovecha la fila y, si no cabe, se recorta
            // con puntos suspensivos sin empujar la etiqueta.
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = valor,
                style = if (destacada) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = if (destacada) FontWeight.Bold else FontWeight.Medium,
                color = colorValor,
                textAlign = TextAlign.End,
                // Una cifra nunca se parte en dos líneas.
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (alPulsar != null) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Filled.Place,
                    contentDescription = "Abrir en el mapa",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Mensaje para cuando todavía no hay datos, con su icono. */
@Composable
fun SinDatos(
    texto: String,
    modifier: Modifier = Modifier,
    icono: ImageVector = Icons.Filled.CalendarMonth,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** Campo de texto con las esquinas redondeadas y aspecto relleno. */
@Composable
fun CampoTexto(
    valor: String,
    etiqueta: String,
    onValorCambia: (String) -> Unit,
    modifier: Modifier = Modifier,
    lineas: Int = 1,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    sufijo: String? = null,
    soporte: String? = null,
    icono: ImageVector? = null,
    alCambiarFoco: ((Boolean) -> Unit)? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorCambia,
        label = { Text(etiqueta) },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (alCambiarFoco == null) Modifier
                else Modifier.onFocusChanged { alCambiarFoco(it.isFocused) }
            ),
        singleLine = lineas == 1,
        minLines = lineas,
        shape = RoundedCornerShape(14.dp),
        leadingIcon = icono?.let { { Icon(it, contentDescription = null) } },
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
        suffix = sufijo?.let { { Text(it) } },
        supportingText = soporte?.let { { Text(it) } },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

/**
 * Campo de dirección que va proponiendo direcciones mientras se escribe.
 *
 * Las sugerencias se piden a OpenStreetMap y al geocodificador del propio móvil
 * (gratuitos y sin clave). Al tocar una, se copia entera en el campo. Si no hay
 * internet, se comporta como un campo normal y la dirección se escribe a mano.
 */
@Composable
fun CampoDireccion(
    valor: String,
    etiqueta: String,
    onValorCambia: (String) -> Unit,
    modifier: Modifier = Modifier,
    soporte: String? = null,
    icono: ImageVector? = null,
) {
    var sugerencias by remember { mutableStateOf(emptyList<String>()) }
    var buscando by remember { mutableStateOf(false) }
    // Las sugerencias solo salen mientras se está escribiendo en el campo.
    var enfocado by remember { mutableStateOf(false) }
    // Se pone a true al elegir una sugerencia, para no volver a buscarla.
    var saltarBusqueda by remember { mutableStateOf(false) }
    val contexto = LocalContext.current
    val preferencias = remember(contexto) {
        contexto.getSharedPreferences("busqueda_direcciones", Context.MODE_PRIVATE)
    }
    var permisoUbicacion by remember { mutableStateOf(tienePermisoUbicacion(contexto)) }
    val pedirUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        permisoUbicacion = concedido
    }
    val vibrar = vibracionLigera()

    // El permiso se pide una sola vez, cuando ya se está escribiendo una
    // dirección. Si se concede, las sugerencias se ordenan por cercanía; si
    // no, se busca igual que antes.
    LaunchedEffect(enfocado, valor) {
        if (enfocado &&
            valor.trim().length >= 4 &&
            !permisoUbicacion &&
            !preferencias.getBoolean("ubicacion_preguntada", false)
        ) {
            preferencias.edit().putBoolean("ubicacion_preguntada", true).apply()
            pedirUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(valor, enfocado, permisoUbicacion) {
        // Al salir del campo se quita la lista y se deja solo lo escrito.
        if (!enfocado) {
            saltarBusqueda = false
            sugerencias = emptyList()
            buscando = false
            return@LaunchedEffect
        }
        if (saltarBusqueda) {
            saltarBusqueda = false
            return@LaunchedEffect
        }
        sugerencias = emptyList()
        if (valor.trim().length < 4) return@LaunchedEffect
        delay(500) // Se espera a que deje de escribir antes de preguntar.
        buscando = true
        try {
            sugerencias = buscarDirecciones(valor, contexto)
        } finally {
            buscando = false
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        CampoTexto(
            valor = valor,
            etiqueta = etiqueta,
            onValorCambia = onValorCambia,
            soporte = soporte,
            icono = icono,
            alCambiarFoco = { enfocado = it },
        )
        if (buscando) {
            Text(
                text = "Buscando direcciones…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        if (sugerencias.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier
                        // Con muchas sugerencias y la letra grande, la lista
                        // se salía de la pantalla: ahora se desplaza.
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    sugerencias.forEach { direccion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vibrar()
                                    saltarBusqueda = true
                                    sugerencias = emptyList()
                                    onValorCambia(direccion)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = direccion,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Campo de solo lectura que abre un selector. */
@Composable
fun CampoSelector(
    etiqueta: String,
    valor: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textoAccion: String? = "Cambiar",
    ajustarTexto: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier) {
        // El texto de un campo estrecho (la fecha comparte fila con la hora) se
        // adapta al ancho disponible. Crece con la letra del móvil hasta donde
        // cabe; si la letra es muy grande, se queda en el tamaño que entra para
        // que la fecha no se corte.
        val escala = LocalDensity.current.fontScale
        val anchoTexto = (maxWidth - if (textoAccion == null) 72.dp else 148.dp)
            .coerceAtLeast(1.dp)
        val tamTexto = if (ajustarTexto) {
            val porLetra = 16.dp * escala
            // 0,55 em por carácter: una fecha dd/MM/yyyy cabe entera sin
            // quedarse más pequeña de lo necesario cuando la letra es normal.
            val porAncho = anchoTexto / (valor.length.coerceAtLeast(1) * 0.55f)
            minOf(porLetra, porAncho).coerceAtLeast(10.dp)
        } else {
            null
        }
        OutlinedTextField(
            value = valor,
            onValueChange = { },
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(icono, contentDescription = null) },
            trailingIcon = textoAccion?.let {
                {
                    TextButton(onClick = onClick) {
                        // Tamaño fijo: con la letra grande el botón se comía
                        // el sitio y la fecha se cortaba.
                        Text(it, fontSize = tamFijo(13.dp))
                    }
                }
            },
            textStyle = if (tamTexto == null) {
                LocalTextStyle.current
            } else {
                LocalTextStyle.current.copy(
                    fontSize = tamFijo(tamTexto),
                    lineHeight = tamFijo(tamTexto * 1.2f),
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        // Capa transparente: así se puede pulsar en cualquier parte del campo,
        // no solo en el botón de la derecha.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoFecha(
    fechaInicial: LocalDate,
    titulo: String = "Elegir fecha",
    onCancelar: () -> Unit,
    onAceptar: (LocalDate) -> Unit,
) {
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = fechaInicial.toEpochDay() * MILISEGUNDOS_POR_DIA,
    )
    DialogoApp(
        titulo = titulo,
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = {
                    val milis = estado.selectedDateMillis
                    if (milis != null) onAceptar(LocalDate.ofEpochDay(milis / MILISEGUNDOS_POR_DIA))
                    else onCancelar()
                }
            ) { Text("Aceptar") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
        desplazable = false,
        anchoCompleto = true,
        rellenoHorizontal = 8.dp,
    ) {
        // El calendario de Android tiene un ancho fijo. Se le da una ventana
        // más ancha para que quepa entero y, si la pantalla aún es estrecha,
        // se reduce un poco para no cortar los días por la derecha.
        val densidad = LocalDensity.current
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val escalaAncho = if (maxWidth < 360.dp) {
                (maxWidth / 360.dp).coerceIn(0.6f, 1f)
            } else {
                1f
            }
            CompositionLocalProvider(
                LocalDensity provides Density(densidad.density * escalaAncho, 1f)
            ) {
                DatePicker(
                    state = estado,
                    title = null,
                    headline = null,
                    showModeToggle = false,
                    colors = DatePickerDefaults.colors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        headlineContentColor = MaterialTheme.colorScheme.onSurface,
                        weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        navigationContentColor = MaterialTheme.colorScheme.onSurface,
                        yearContentColor = MaterialTheme.colorScheme.onSurface,
                        currentYearContentColor = MaterialTheme.colorScheme.primary,
                        selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                        selectedYearContainerColor = MaterialTheme.colorScheme.primary,
                        dayContentColor = MaterialTheme.colorScheme.onSurface,
                        selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                        selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                        todayContentColor = MaterialTheme.colorScheme.primary,
                        todayDateBorderColor = MaterialTheme.colorScheme.primary,
                        dividerColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoHora(
    minutosIniciales: Int,
    onCancelar: () -> Unit,
    onAceptar: (Int) -> Unit,
) {
    val estado = rememberTimePickerState(
        initialHour = minutosIniciales / 60,
        initialMinute = minutosIniciales % 60,
        is24Hour = true,
    )
    DialogoApp(
        titulo = "Elegir hora",
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(onClick = { onAceptar(estado.hour * 60 + estado.minute) }) {
                Text("Aceptar")
            }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
        desplazable = false,
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TimePicker(state = estado)
        }
    }
}

@Composable
fun DialogoConfirmacion(
    titulo: String,
    mensaje: String,
    textoAceptar: String = "Aceptar",
    onCancelar: () -> Unit,
    onAceptar: () -> Unit,
) {
    DialogoApp(
        titulo = titulo,
        onCerrar = onCancelar,
        botonPrincipal = { TextButton(onClick = onAceptar) { Text(textoAceptar) } },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    ) {
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Icono de calendario, reutilizado en los campos de fecha. */
val IconoFecha = Icons.Filled.CalendarMonth
/** Icono de reloj, reutilizado en los campos de hora. */
val IconoHora = Icons.Filled.Schedule
/** Icono de dirección. */
val IconoUbicacion = Icons.Filled.Place
/** Icono de cliente. */
val IconoCliente = Icons.Filled.Person

/** Diálogo genérico para elegir un elemento de una lista. */
@Composable
fun <T> DialogoSeleccion(
    titulo: String,
    opciones: List<T>,
    etiqueta: (T) -> String,
    onCancelar: () -> Unit,
    onElegir: (T) -> Unit,
    detalle: (T) -> String? = { null },
) {
    DialogoLista(titulo = titulo, onCancelar = onCancelar) {
        if (opciones.isEmpty()) {
            item { SinDatos("No hay opciones disponibles.") }
        } else {
            items(opciones) { opcion ->
                FilaOpcion(
                    texto = etiqueta(opcion),
                    detalle = detalle(opcion),
                    onClick = { onElegir(opcion) },
                )
            }
        }
    }
}

/**
 * Igual que [DialogoSeleccion], pero con un buscador arriba.
 * Se usa, por ejemplo, para encontrar un cliente entre muchos.
 */
@Composable
fun <T> DialogoSeleccionBuscable(
    titulo: String,
    opciones: List<T>,
    etiqueta: (T) -> String,
    detalle: (T) -> String?,
    textoParaBuscar: (T) -> String,
    onCancelar: () -> Unit,
    onElegir: (T) -> Unit,
) {
    var busqueda by remember { mutableStateOf("") }
    val filtradas = remember(opciones, busqueda) {
        if (busqueda.isBlank()) {
            opciones
        } else {
            val texto = busqueda.trim().lowercase()
            opciones.filter { textoParaBuscar(it).lowercase().contains(texto) }
        }
    }

    DialogoLista(
        titulo = titulo,
        onCancelar = onCancelar,
        textoBusqueda = busqueda,
        onBusquedaCambia = { busqueda = it },
    ) {
        if (filtradas.isEmpty()) {
            item {
                SinDatos(
                    "Ningún resultado coincide con «$busqueda».",
                    icono = Icons.Filled.Search,
                )
            }
        } else {
            items(filtradas) { opcion ->
                FilaOpcion(
                    texto = etiqueta(opcion),
                    detalle = detalle(opcion),
                    onClick = { onElegir(opcion) },
                )
            }
        }
    }
}

/**
 * Diálogo para elegir varios elementos de una lista con casillas. Se usa para
 * añadir o quitar servicios de una cita.
 */
@Composable
fun <T> DialogoSeleccionMultiple(
    titulo: String,
    opciones: List<T>,
    etiqueta: (T) -> String,
    detalle: (T) -> String?,
    id: (T) -> Long,
    seleccionados: Set<Long>,
    onCancelar: () -> Unit,
    onAceptar: (List<T>) -> Unit,
) {
    var busqueda by remember { mutableStateOf("") }
    var elegidos by remember(seleccionados) { mutableStateOf(seleccionados) }
    val filtradas = if (busqueda.isBlank()) {
        opciones
    } else {
        val texto = busqueda.trim().lowercase()
        opciones.filter { etiqueta(it).lowercase().contains(texto) }
    }

    DialogoApp(
        titulo = titulo,
        onCerrar = onCancelar,
        botonPrincipal = {
            TextButton(
                onClick = { onAceptar(opciones.filter { id(it) in elegidos }) },
                enabled = elegidos.isNotEmpty(),
            ) { Text("Aplicar (${elegidos.size})") }
        },
        botonSecundario = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
        desplazable = false,
    ) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            label = { Text("Buscar") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        )
        if (filtradas.isEmpty()) {
            SinDatos("No hay servicios disponibles.", icono = Icons.Filled.Search)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(filtradas) { opcion ->
                    val elegido = id(opcion) in elegidos
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                elegidos = if (elegido) {
                                    elegidos - id(opcion)
                                } else {
                                    elegidos + id(opcion)
                                }
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = elegido, onCheckedChange = null)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                text = etiqueta(opcion),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            detalle(opcion)?.takeIf { it.isNotBlank() }?.let { texto ->
                                Text(
                                    text = texto,
                                    style = MaterialTheme.typography.bodySmall,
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

/** Lista de opciones compartida por los dos diálogos de selección. */
@Composable
private fun DialogoLista(
    titulo: String,
    onCancelar: () -> Unit,
    textoBusqueda: String? = null,
    onBusquedaCambia: (String) -> Unit = {},
    contenido: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    DialogoApp(
        titulo = titulo,
        onCerrar = onCancelar,
        botonPrincipal = { TextButton(onClick = onCancelar) { Text("Cerrar") } },
        botonSecundario = null,
        desplazable = false,
    ) {
        if (textoBusqueda != null) {
            OutlinedTextField(
                value = textoBusqueda,
                onValueChange = onBusquedaCambia,
                label = { Text("Buscar") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            )
        }
        LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
            contenido()
        }
    }
}

/** Una fila pulsable dentro de los diálogos de selección. */
@Composable
private fun FilaOpcion(
    texto: String,
    detalle: String?,
    onClick: () -> Unit,
) {
    val vibrar = vibracionLigera()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                // Al elegir una opción de una lista, vibración suave.
                vibrar()
                onClick()
            }
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!detalle.isNullOrBlank()) {
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val MILISEGUNDOS_POR_DIA = 86_400_000L
