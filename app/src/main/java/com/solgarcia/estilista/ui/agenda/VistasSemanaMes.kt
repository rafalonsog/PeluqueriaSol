package com.solgarcia.estilista.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.Actividad
import com.solgarcia.estilista.datos.Cita
import com.solgarcia.estilista.ui.actividad.HojaActividad
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.Medidas
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.TarjetaActividad
import com.solgarcia.estilista.ui.componentes.TarjetaCita
import com.solgarcia.estilista.ui.componentes.TextoDeFecha
import com.solgarcia.estilista.ui.componentes.colorActividad
import com.solgarcia.estilista.ui.componentes.colorDeEstado
import com.solgarcia.estilista.ui.componentes.citaAtrasada
import com.solgarcia.estilista.ui.navegacion.BarraInferior
import com.solgarcia.estilista.ui.navegacion.Rutas
import com.solgarcia.estilista.ui.navegacion.SeccionPrincipal
import com.solgarcia.estilista.ui.theme.Blanco
import com.solgarcia.estilista.ui.theme.PlatinoClaro
import com.solgarcia.estilista.ui.theme.Transparente
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.ui.theme.tamFijo
import com.solgarcia.estilista.util.DIAS_SEMANA_CORTOS
import com.solgarcia.estilista.util.FORMATO_DIA_MES
import com.solgarcia.estilista.util.FORMATO_MES_LARGO
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.domingoDe
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.lunesDe
import java.time.YearMonth
import kotlinx.coroutines.launch

/** Vista de la semana completa, con las citas agrupadas por día. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemanaScreen(
    vm: AgendaViewModel,
    onNavegar: (String) -> Unit,
    onVolver: () -> Unit,
) {
    val dia by vm.dia.collectAsStateWithLifecycle()
    val citas by vm.citasDeLaSemana.collectAsStateWithLifecycle()
    val actividades by vm.actividadesDeLaSemana.collectAsStateWithLifecycle()
    val clientes by vm.clientes.collectAsStateWithLifecycle()
    var seleccionada by remember { mutableStateOf<Cita?>(null) }
    var actividadSeleccionada by remember { mutableStateOf<Actividad?>(null) }
    val alcance = rememberCoroutineScope()

    val lunes = lunesDe(dia.aFecha())
    val domingo = domingoDe(dia.aFecha())
    val resumen = vm.resumen(citas)

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Semana",
                onVolver = onVolver,
                acciones = {
                    IconButton(onClick = { onNavegar(Rutas.MES) }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Vista mensual")
                    }
                    IconButton(onClick = { onNavegar(Rutas.AJUSTES) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
                    }
                },
            )
        },
        bottomBar = { BarraInferior(SeccionPrincipal.AGENDA) { onNavegar(it.ruta) } },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno),
            contentPadding = Medidas.listaSinBoton,
            verticalArrangement = Arrangement.spacedBy(Medidas.entreElementos),
        ) {
            item {
                NavegadorPeriodo(
                    texto = "${lunes.format(FORMATO_DIA_MES)} — ${domingo.format(FORMATO_DIA_MES)}",
                    onAnterior = vm::semanaAnterior,
                    onSiguiente = vm::semanaSiguiente,
                    onActual = vm::irAHoy,
                    textoActual = "Ir a la semana actual",
                    esActual = lunes == lunesDe(java.time.LocalDate.now()),
                )
            }
            item { TarjetasResumen(resumen) }

            if (citas.isEmpty() && actividades.isEmpty()) {
                item { SinDatos("No hay ninguna cita ni actividad esta semana.") }
            }

            items((0..6).toList()) { indice ->
                val fecha = lunes.plusDays(indice.toLong())
                val citasDelDia = citas.filter { it.fecha == fecha.toEpochDay() }
                val actividadesDelDia = actividades.filter { it.fecha == fecha.toEpochDay() }
                val delDia = entradasDe(citasDelDia, actividadesDelDia)
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = DIAS_SEMANA_CORTOS[indice],
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(
                            text = fecha.format(FORMATO_DIA_MES).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        if (citasDelDia.isNotEmpty()) {
                            Text(
                                text = euros(
                                    citasDelDia.filter { it.importeCobradoCentimos != null }
                                        .sumOf { it.importeCobradoCentimos ?: 0 }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (delDia.isEmpty()) {
                        Text(
                            text = "Sin citas ni actividades",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                        )
                    } else {
                        delDia.forEach { entrada ->
                            when (entrada) {
                                is EntradaAgenda.Trabajo -> TarjetaCita(
                                    cita = entrada.cita,
                                    nombreCliente = entrada.cita.clienteId
                                        ?.let { clientes[it]?.nombre },
                                    onClick = { seleccionada = entrada.cita },
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )

                                is EntradaAgenda.Personal -> TarjetaActividad(
                                    actividad = entrada.actividad,
                                    onClick = { actividadSeleccionada = entrada.actividad },
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }
                    }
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

/** Vista de mes: rejilla con un punto de color por cada cita del día. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MesScreen(
    vm: AgendaViewModel,
    onNavegar: (String) -> Unit,
    onVolver: () -> Unit,
) {
    val dia by vm.dia.collectAsStateWithLifecycle()
    val citas by vm.citasDelMes.collectAsStateWithLifecycle()
    val actividades by vm.actividadesDelMes.collectAsStateWithLifecycle()
    val mes = YearMonth.from(dia.aFecha())
    val resumen = vm.resumen(citas)

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Mes",
                onVolver = onVolver,
                acciones = {
                    IconButton(onClick = { onNavegar(Rutas.SEMANA) }) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Vista semanal")
                    }
                    IconButton(onClick = { onNavegar(Rutas.AJUSTES) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
                    }
                },
            )
        },
        bottomBar = { BarraInferior(SeccionPrincipal.AGENDA) { onNavegar(it.ruta) } },
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(
                    start = Medidas.lateral,
                    end = Medidas.lateral,
                    top = Medidas.superior,
                ),
        ) {
            NavegadorPeriodo(
                texto = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
                onAnterior = vm::mesAnterior,
                onSiguiente = vm::mesSiguiente,
                onActual = vm::irAHoy,
                textoActual = "Ir al mes actual",
                esActual = mes == java.time.YearMonth.now(),
            )
            Spacer(Modifier.height(8.dp))
            TarjetasResumen(resumen)
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                DIAS_SEMANA_CORTOS.forEach { nombre ->
                    Text(
                        text = nombre,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            RejillaMes(
                mes = mes,
                citas = citas,
                actividades = actividades,
                diaSeleccionado = dia,
                onElegirDia = { fecha ->
                    vm.irA(fecha)
                    onVolver()
                },
            )
        }
    }
}

@Composable
private fun RejillaMes(
    mes: YearMonth,
    citas: List<Cita>,
    actividades: List<Actividad>,
    diaSeleccionado: Long,
    onElegirDia: (Long) -> Unit,
) {
    val primerDia = mes.atDay(1)
    val desplazamiento = primerDia.dayOfWeek.value - 1 // 0 = lunes
    val totalDias = mes.lengthOfMonth()
    val celdas = desplazamiento + totalDias
    val filas = (celdas + 6) / 7

    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(filas) { fila ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { columna ->
                    val numeroDia = fila * 7 + columna - desplazamiento + 1
                    Box(modifier = Modifier.weight(1f)) {
                        if (numeroDia in 1..totalDias) {
                            val fecha = mes.atDay(numeroDia)
                            val epoch = fecha.toEpochDay()
                            val delDia = citas.filter { it.fecha == epoch }
                            val actividadesDelDia = actividades.filter { it.fecha == epoch }
                            CeldaDia(
                                numero = numeroDia,
                                citas = delDia,
                                actividades = actividadesDelDia,
                                esHoy = fecha == java.time.LocalDate.now(),
                                esSeleccionado = epoch == diaSeleccionado,
                                onClick = { onElegirDia(epoch) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CeldaDia(
    numero: Int,
    citas: List<Cita>,
    actividades: List<Actividad>,
    esHoy: Boolean,
    esSeleccionado: Boolean,
    onClick: () -> Unit,
) {
    val colorFondo = when {
        esSeleccionado -> MaterialTheme.colorScheme.primary
        esHoy -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val colorTexto = when {
        esSeleccionado -> MaterialTheme.colorScheme.onPrimary
        esHoy -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = numero.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = colorTexto,
                fontWeight = if (esHoy || esSeleccionado) FontWeight.Bold else FontWeight.Normal,
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                // Si hay actividades, se reserva un punto para ellas y se
                // enseñan como mucho dos citas: así nunca se pierden de vista.
                val maxCitas = if (actividades.isEmpty()) 3 else 2
                citas.take(maxCitas).forEach { cita ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colorDeEstado(cita.estado, citaAtrasada(cita))),
                    )
                }
                if (actividades.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colorActividad()),
                    )
                }
            }
        }
    }
}

@Composable
fun NavegadorPeriodo(
    texto: String,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onActual: () -> Unit,
    textoActual: String,
    esActual: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val m = marca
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
                        contentDescription = "Anterior",
                        tint = Blanco,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    // Si ya estamos en el periodo actual no se muestra el
                    // botón y la fecha se centra sola. Si no, la fecha y el
                    // botón van centrados como un bloque. En los dos casos la
                    // tarjeta conserva el mismo alto.
                    val hueco = if (esActual) Medidas.huecoNavegador else Medidas.margenNavegador
                    Spacer(Modifier.height(hueco))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // El hueco de la fecha crece con la letra del móvil.
                            .height(24.dp * LocalDensity.current.fontScale),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextoDeFecha(
                            texto = texto,
                            modifier = Modifier.fillMaxWidth(),
                            color = Blanco,
                            peso = FontWeight.SemiBold,
                        )
                    }
                    if (!esActual) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(Medidas.huecoNavegador),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(
                                onClick = onActual,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(Medidas.huecoNavegador),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = textoActual,
                                    color = PlatinoClaro,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = tamFijo(12.dp),
                                    lineHeight = tamFijo(14.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(hueco))
                }
                IconButton(onClick = onSiguiente) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = "Siguiente",
                        tint = Blanco,
                    )
                }
            }
        }
    }
}
