package com.solgarcia.estilista.ui.informes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.datos.Exportador
import com.solgarcia.estilista.ui.agenda.NavegadorPeriodo
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.FilaDato
import com.solgarcia.estilista.ui.componentes.Medidas
import com.solgarcia.estilista.ui.componentes.SinDatos
import com.solgarcia.estilista.ui.componentes.TarjetaDato
import com.solgarcia.estilista.ui.componentes.tamCifraDeResumen
import com.solgarcia.estilista.ui.componentes.TituloSeccion
import com.solgarcia.estilista.ui.navegacion.BarraInferior
import com.solgarcia.estilista.ui.navegacion.SeccionPrincipal
import com.solgarcia.estilista.ui.theme.AzulVivo
import com.solgarcia.estilista.ui.theme.EstadoCobrado
import com.solgarcia.estilista.ui.theme.EstadoCobradoOscuro
import com.solgarcia.estilista.ui.theme.marca
import com.solgarcia.estilista.util.FORMATO_MES_LARGO
import com.solgarcia.estilista.util.euros
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformesScreen(
    vm: InformesViewModel,
    onNavegar: (String) -> Unit,
) {
    val mes by vm.mes.collectAsStateWithLifecycle()
    val datos by vm.datos.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var exportando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val informe = vm.informe(mes, datos)
    val comparativa = vm.comparativa(mes, datos)
    val anual = vm.resumenAnual(mes.year, datos)
    val verde = if (marca.esOscuro) EstadoCobradoOscuro else EstadoCobrado
    // Colores de la sección: el beneficio va en verde y los ingresos en platino.
    val colorBeneficio = verde
    val colorIngresos = marca.platino

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = "Informes",
                subtitulo = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
            )
        },
        bottomBar = { BarraInferior(SeccionPrincipal.INFORMES) { onNavegar(it.ruta) } },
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
                    texto = mes.format(FORMATO_MES_LARGO).replaceFirstChar { it.uppercase() },
                    onAnterior = vm::mesAnterior,
                    onSiguiente = vm::mesSiguiente,
                    onActual = vm::irAlMesActual,
                    textoActual = "Ir al mes actual",
                    esActual = mes == java.time.YearMonth.now(),
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tamCifra = tamCifraDeResumen(
                        listOf(euros(informe.ingresosCentimos), euros(informe.gastosCentimos))
                    )
                    TarjetaDato(
                        titulo = "Ingresos",
                        valor = euros(informe.ingresosCentimos),
                        color = colorIngresos,
                        modifier = Modifier.weight(1f),
                        tamCifra = tamCifra,
                    )
                    TarjetaDato(
                        titulo = "Gastos",
                        valor = euros(informe.gastosCentimos),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                        tamCifra = tamCifra,
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tamCifra = tamCifraDeResumen(
                        listOf(
                            euros(informe.beneficioCentimos),
                            euros(informe.pendienteCentimos),
                        )
                    )
                    TarjetaDato(
                        titulo = "Beneficio",
                        valor = euros(informe.beneficioCentimos),
                        color = colorBeneficio,
                        modifier = Modifier.weight(1f),
                        tamCifra = tamCifra,
                    )
                    TarjetaDato(
                        titulo = "Sin cobrar",
                        valor = euros(informe.pendienteCentimos),
                        modifier = Modifier.weight(1f),
                        tamCifra = tamCifra,
                    )
                }
            }

            item { TituloSeccion("Cómo se ha cobrado", color = colorIngresos) }
            item {
                if (informe.porMetodo.isEmpty()) {
                    SinDatos("Todavía no hay cobros este mes.")
                } else {
                    Column {
                        informe.porMetodo.forEach { concepto ->
                            BarraConcepto(
                                concepto = concepto,
                                maximo = informe.ingresosCentimos,
                                color = colorIngresos,
                            )
                        }
                    }
                }
            }

            item { TituloSeccion("Por servicio", color = AzulVivo) }
            item {
                if (informe.porServicio.isEmpty()) {
                    SinDatos("Todavía no hay servicios cobrados este mes.")
                } else {
                    Column {
                        informe.porServicio.forEach { concepto ->
                            BarraConcepto(
                                concepto = concepto,
                                maximo = informe.porServicio.first().centimos,
                                color = AzulVivo,
                            )
                        }
                    }
                }
            }

            item {
                TituloSeccion(
                    "Comparación del beneficio con los meses anteriores",
                    color = colorBeneficio,
                )
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val maximo = comparativa.maxOfOrNull { it.centimos } ?: 0
                        comparativa.forEach { concepto ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = concepto.nombre,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.width(76.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    if (maximo > 0 && concepto.centimos > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(
                                                    (concepto.centimos.toFloat() / maximo.toFloat())
                                                        .coerceIn(0f, 1f)
                                                )
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(colorBeneficio),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = euros(concepto.centimos),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (concepto.centimos < 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.width(72.dp),
                                )
                            }
                        }
                    }
                }
            }

            item { TituloSeccion("Resumen anual ${anual.anio}") }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        FilaDato("Ingresos del año", euros(anual.ingresosCentimos))
                        FilaDato("Gastos del año", euros(anual.gastosCentimos))
                        FilaDato("Beneficio del año", euros(anual.beneficioCentimos), destacada = true)
                        FilaDato(
                            etiqueta = "Beneficio medio al mes",
                            valor = euros(anual.beneficioMedioMensual),
                        )
                        FilaDato(
                            etiqueta = "Citas cerradas en el mes",
                            valor = "${informe.numeroCitasCerradas} de ${informe.numeroCitas}",
                        )
                    }
                }
            }

            item { TituloSeccion("Copia y exportación") }
            item {
                Column {
                    Button(
                        onClick = {
                            exportando = true
                            error = null
                            alcance.launch {
                                try {
                                    val hojas = Exportador.construirHojas(vm.repositorioParaExportar)
                                    val archivo = Exportador.escribir(contexto, hojas)
                                    Exportador.compartir(contexto, archivo)
                                } catch (e: Exception) {
                                    error = e.message ?: "No se ha podido crear el archivo"
                                } finally {
                                    exportando = false
                                }
                            }
                        },
                        enabled = !exportando,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (exportando) "Preparando el Excel…" else "Exportar a Excel")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Se genera un único archivo con todas las pestañas (citas, servicios de " +
                            "citas, ingresos, ingresos rápidos, gastos, clientes, catálogo de servicios " +
                            "y resumen). Desde el menú que se abre puedes guardarlo en el móvil o " +
                            "subirlo a Google Drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    error?.let { mensaje ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = mensaje,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraConcepto(
    concepto: ConceptoImporte,
    maximo: Int,
    color: androidx.compose.ui.graphics.Color,
) {
    val fraccion = if (maximo <= 0) 0f else (concepto.centimos.toFloat() / maximo.toFloat()).coerceIn(0f, 1f)
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = concepto.nombre,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = euros(concepto.centimos),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraccion)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}
