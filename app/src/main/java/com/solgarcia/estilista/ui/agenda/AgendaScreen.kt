package com.solgarcia.estilista.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.R
import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.ui.actividad.HojaActividad
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.ContenidoCristal
import com.solgarcia.estilista.ui.componentes.Medidas
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.TarjetaActividad
import com.solgarcia.estilista.ui.componentes.TarjetaCita
import com.solgarcia.estilista.ui.componentes.TarjetaDato
import com.solgarcia.estilista.ui.componentes.TextoDeFecha
import com.solgarcia.estilista.ui.componentes.tamCifraDeResumen
import com.solgarcia.estilista.ui.componentes.rememberCristal
import com.solgarcia.estilista.ui.navegacion.BarraInferior
import com.solgarcia.estilista.ui.navegacion.Rutas
import com.solgarcia.estilista.ui.navegacion.SeccionPrincipal
import com.solgarcia.estilista.ui.theme.Blanco
import com.solgarcia.estilista.ui.theme.PlatinoClaro
import com.solgarcia.estilista.ui.theme.Transparente
import com.solgarcia.estilista.ui.theme.EstadoCobrado
import com.solgarcia.estilista.ui.theme.EstadoCobradoOscuro
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.ui.theme.tamFijo
import com.solgarcia.estilista.util.FORMATO_DIA_LARGO
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.fechaLarga
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Pantalla principal: la agenda del día. */
@Composable
fun AgendaScreen(
    vm: AgendaViewModel,
    onNavegar: (String) -> Unit,
    onAbrirRecordatorios: () -> Unit,
) {
    val dia by vm.dia.collectAsStateWithLifecycle()
    val citas by vm.citasDelDia.collectAsStateWithLifecycle()
    val actividades by vm.actividadesDelDia.collectAsStateWithLifecycle()
    val clientes by vm.clientes.collectAsStateWithLifecycle()
    var seleccionada by remember { mutableStateOf<Cita?>(null) }
    var actividadSeleccionada by remember { mutableStateOf<Actividad?>(null) }
    var menuNuevo by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val fecha = dia.aFecha()
    val cristal = rememberCristal()

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Sol Estilista",
                subtitulo = fechaLarga(fecha),
                acciones = {
                    IconButton(onClick = {
                        menuNuevo = false
                        onAbrirRecordatorios()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_whatsapp),
                            contentDescription = "Recordatorios por WhatsApp",
                        )
                    }
                    IconButton(onClick = {
                        menuNuevo = false
                        onNavegar(Rutas.SEMANA)
                    }) {
                        Icon(Icons.Filled.CalendarViewWeek, contentDescription = "Vista semanal")
                    }
                    IconButton(onClick = {
                        menuNuevo = false
                        onNavegar(Rutas.MES)
                    }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Vista mensual")
                    }
                    IconButton(onClick = {
                        menuNuevo = false
                        onNavegar(Rutas.AJUSTES)
                    }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
                    }
                },
            )
        },
        floatingActionButton = {
            MenuNuevo(
                abierto = menuNuevo,
                onAlternar = { menuNuevo = !menuNuevo },
                onCitaTrabajo = {
                    menuNuevo = false
                    onNavegar(Rutas.editorCita(fecha = dia))
                },
                onActividad = {
                    menuNuevo = false
                    onNavegar(Rutas.editorActividad(fecha = dia))
                },
                cristal = cristal,
            )
        },
        bottomBar = {
            BarraInferior(SeccionPrincipal.AGENDA) {
                menuNuevo = false
                onNavegar(it.ruta)
            }
        },
    ) { relleno ->
        ContenidoCristal(cristal) {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(relleno),
                    contentPadding = Medidas.listaConBoton,
                    verticalArrangement = Arrangement.spacedBy(Medidas.entreElementos),
                ) {
                    item {
                        NavegadorFecha(
                            fecha = fecha,
                            onAnterior = vm::diaAnterior,
                            onSiguiente = vm::diaSiguiente,
                            onHoy = vm::irAHoy,
                        )
                    }
                    item { TarjetasResumen(vm.resumen(citas)) }

                    val entradas = entradasDe(citas, actividades)
                    if (entradas.isEmpty()) {
                        item {
                            SinDatos(
                                "No hay nada para este día.\nPulsa «Nuevo» para añadir una cita o una actividad.",
                                icono = Icons.Filled.EventAvailable,
                            )
                        }
                    } else {
                        items(entradas, key = { it.clave }) { entrada ->
                            when (entrada) {
                                is EntradaAgenda.Trabajo -> {
                                    val cita = entrada.cita
                                    Column {
                                        TarjetaCita(
                                            cita = cita,
                                            nombreCliente = cita.clienteId?.let { clientes[it]?.nombre },
                                            onClick = { seleccionada = cita },
                                        )
                                        if (seSolapaConOtra(cita, citas)) {
                                            Text(
                                                text = "Se solapa con otra cita",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 14.dp, top = 2.dp),
                                            )
                                        }
                                    }
                                }

                                is EntradaAgenda.Personal -> {
                                    TarjetaActividad(
                                        actividad = entrada.actividad,
                                        onClick = { actividadSeleccionada = entrada.actividad },
                                    )
                                }
                            }
                        }
                    }
                }

                // Tocar fuera del menú «Nuevo» lo cierra.
                if (menuNuevo) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { menuNuevo = false },
                    )
                }
            }
        }
    }

    seleccionada?.let { cita ->
        HojaCitaConAcciones(
            vm = vm,
            cita = cita,
            clientes = clientes,
            onCerrar = { seleccionada = null },
            onEditar = { elegida ->
                seleccionada = null
                onNavegar(Rutas.editorCita(citaId = elegida.id))
            },
        )
    }

    actividadSeleccionada?.let { actividad ->
        HojaActividad(
            actividad = actividad,
            onCerrar = { actividadSeleccionada = null },
            onEditar = {
                actividadSeleccionada = null
                onNavegar(Rutas.editorActividad(actividadId = actividad.id))
            },
            onBorrar = {
                actividadSeleccionada = null
                alcance.launch { vm.borrarActividad(actividad) }
            },
        )
    }
}

/** Dos citas se solapan si sus intervalos de tiempo se cruzan. */
fun seSolapaConOtra(cita: Cita, todas: List<Cita>): Boolean {
    val inicio = cita.horaMinutos
    val fin = inicio + cita.duracionMinutos
    return todas.any { otra ->
        otra.id != cita.id &&
            otra.estado != com.solgarcia.estilista.modelo.EstadoCita.CANCELADO &&
            cita.estado != com.solgarcia.estilista.modelo.EstadoCita.CANCELADO &&
            inicio < otra.horaMinutos + otra.duracionMinutos &&
            otra.horaMinutos < fin
    }
}

/**
 * Cabecera con el día elegido: un degradado en azul de marca, con el nombre
 * del día en blanco y el botón de volver a hoy en platino.
 */
@Composable
fun NavegadorFecha(
    fecha: LocalDate,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = marca
    val esHoy = fecha == LocalDate.now()
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Transparente),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(m.acento),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onAnterior) {
                    Icon(
                        Icons.Filled.ChevronLeft,
                        contentDescription = "Día anterior",
                        tint = Blanco,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    // Si es hoy no hay botón: la etiqueta y la fecha se
                    // centran como un bloque. Si no, la etiqueta, la fecha y
                    // el botón llenan la tarjeta y la fecha queda centrada.
                    if (esHoy) {
                        Spacer(Modifier.height(Medidas.margenNavegador))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Medidas.huecoNavegador),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (esHoy) "HOY" else fecha.format(FORMATO_DIA_LARGO)
                                .substringBefore(",").uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = tamFijo(12.dp),
                            lineHeight = tamFijo(14.dp),
                            color = PlatinoClaro,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // El hueco de la fecha crece con la letra del móvil.
                            .height(24.dp * LocalDensity.current.fontScale),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextoDeFecha(
                            texto = fechaLarga(fecha),
                            modifier = Modifier.fillMaxWidth(),
                            color = Blanco,
                            peso = FontWeight.SemiBold,
                        )
                    }
                    if (esHoy) {
                        Spacer(Modifier.height(Medidas.margenNavegador))
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(Medidas.huecoNavegador),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(
                                onClick = onHoy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(Medidas.huecoNavegador),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = "Volver a hoy",
                                    color = PlatinoClaro,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = tamFijo(12.dp),
                                    lineHeight = tamFijo(14.dp),
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onSiguiente) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = "Día siguiente",
                        tint = Blanco,
                    )
                }
            }
        }
    }
}

@Composable
fun TarjetasResumen(resumen: ResumenCitas, modifier: Modifier = Modifier) {
    val verde = if (marca.esOscuro) EstadoCobradoOscuro else EstadoCobrado
    // Las tres tarjetas de la fila comparten el tamaño de la cifra: así se
    // ven iguales. Y el tamaño se calcula con el ancho que hay, para que el
    // importe más largo (el del mes) no se corte.
    val cifras = listOf(
        resumen.total.toString(),
        euros(resumen.cobradoCentimos),
        euros(resumen.pendienteCentimos),
    )
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val anchoUtil = (maxWidth - 16.dp) / 3 - 28.dp
        val tamCifra = tamCifraDeResumen(cifras, anchoUtil)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarjetaDato(
                titulo = "Citas",
                valor = cifras[0],
                modifier = Modifier.weight(1f),
                tamCifra = tamCifra,
            )
            TarjetaDato(
                titulo = "Cobrado",
                valor = cifras[1],
                color = verde,
                modifier = Modifier.weight(1f),
                tamCifra = tamCifra,
            )
            TarjetaDato(
                titulo = "Sin pagar",
                valor = cifras[2],
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
                tamCifra = tamCifra,
            )
        }
    }
}
