package com.solgarcia.estilista.datos

import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.util.HojaXlsx
import com.solgarcia.estilista.util.LectorXlsx
import java.io.InputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** Lo que se ha cargado de una pestaña, es decir, de un mes. */
data class ResumenMes(
    val hoja: String,
    val etiqueta: String,
    val leidos: Int,
    val importados: Int,
    val repetidos: Int,
    val totalCentimos: Int,
)

/** Resultado de una importación, para poder enseñárselo al usuario. */
data class ResultadoImportacion(
    val meses: List<ResumenMes> = emptyList(),
    val clientesNuevos: List<String> = emptyList(),
    val vacias: Int = 0,
    val otras: Int = 0,
    val avisos: List<String> = emptyList(),
    val error: String? = null,
) {
    val importados: Int get() = meses.sumOf { it.importados }
    val repetidos: Int get() = meses.sumOf { it.repetidos }
    val totalCentimos: Int get() = meses.sumOf { it.totalCentimos }
}

/**
 * Carga en la base de datos la plantilla de facturación en Excel.
 *
 * La plantilla tiene una pestaña por mes y, dentro, una fila por servicio:
 * el día del mes, el nombre de la clienta y el importe en la columna de la
 * forma de pago (Bizum, Tarjeta o Efectivo). El gasto y el beneficio no se
 * importan: eso se lleva a mano en la aplicación.
 *
 * Cada fila se guarda como una cita ya pagada, para que aparezca en la agenda
 * de su día y cuente en los ingresos y en la ficha de la clienta. Como el
 * Excel no guarda ni la hora ni el servicio, la cita queda a las 00:00 y con
 * el concepto «Importado».
 *
 * Si se vuelve a importar el mismo mes, lo que ya estaba no se duplica: se
 * cuenta el número de citas iguales que hay y solo se añaden las que faltan.
 */
object Importador {

    /** Concepto con el que se quedan las citas que vienen del Excel. */
    private const val CONCEPTO = "Importado"
    private const val NOTA = "Importado desde Excel"

    private const val COLUMNA_DIA = 0
    private const val COLUMNA_NOMBRE = 1
    private const val COLUMNA_BIZUM = 2
    private const val COLUMNA_TARJETA = 3
    private const val COLUMNA_EFECTIVO = 4

    /** Cuántos avisos se guardan antes de resumirlos. */
    private const val MAXIMO_DE_AVISOS = 20

    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    )

    /** Cómo empieza el nombre de cada mes, para reconocer abreviaturas. */
    private val PREFIJOS_DE_MES = listOf(
        "ene" to 1, "feb" to 2, "mar" to 3, "abr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "ago" to 8, "sep" to 9, "set" to 9, "oct" to 10,
        "nov" to 11, "dic" to 12,
    )

    /** Compara dos citas para saber si son la misma que ya estaba. */
    private data class Clave(
        val fecha: Long,
        val clienteId: Long,
        val importeCentimos: Int,
        val metodo: MetodoPago,
    )

    suspend fun importar(repositorio: Repositorio, origen: InputStream): ResultadoImportacion {
        val hojas = LectorXlsx.leer(origen)
        if (hojas.isEmpty()) {
            return ResultadoImportacion(
                error = "El archivo no tiene ninguna hoja que se pueda leer. " +
                    "¿Seguro que es un Excel (.xlsx) guardado con la plantilla?",
            )
        }

        val existentes = contarCitasIguales(repositorio.citasTodasAhora())
        val clientesPorNombre = mutableMapOf<String, Long>()
        repositorio.clientesAhora().forEach { clientesPorNombre[normalizar(it.nombre)] = it.id }

        val meses = mutableListOf<ResumenMes>()
        val clientesNuevos = mutableListOf<String>()
        val avisos = mutableListOf<String>()
        val vistasAhora = mutableMapOf<Clave, Int>()
        var vacias = 0
        var otras = 0

        hojas.forEach { hoja ->
            // En un libro exportado por la aplicación solo interesan las
            // pestañas de la plantilla; las de detalle (Citas, Ingresos,
            // Gastos…) se ignoran sin más.
            if (!esDeLaPlantilla(hoja)) {
                otras++
                return@forEach
            }

            val mes = mesDeLaHoja(hoja)
            if (mes == null) {
                if (tieneDatos(hoja)) {
                    avisos += "La pestaña «${hoja.nombre}» no dice de qué mes es, " +
                        "así que no se ha importado. Ponle el mes al nombre, por ejemplo " +
                        "«fac mayo 27»."
                } else {
                    vacias++
                }
                return@forEach
            }

            var leidos = 0
            var importados = 0
            var repetidos = 0
            var total = 0

            hoja.filas.drop(1).forEachIndexed { posicion, fila ->
                val numeroDeFila = posicion + 2
                val nombre = celda(fila, COLUMNA_NOMBRE)
                if (nombre.isBlank()) return@forEachIndexed
                if (nombre.uppercase(Locale.ROOT).contains("TOTAL")) return@forEachIndexed
                leidos++

                val cobros = cobrosDe(fila)
                if (cobros.isEmpty()) {
                    avisos += "«${hoja.nombre}», fila $numeroDeFila: «$nombre» no tiene " +
                        "importe en Bizum, Tarjeta ni Efectivo."
                    return@forEachIndexed
                }
                if (cobros.size > 1) {
                    avisos += "«${hoja.nombre}», fila $numeroDeFila: «$nombre» tiene importe " +
                        "en más de una forma de pago y no se sabe cuál elegir. Se ha saltado."
                    return@forEachIndexed
                }
                val (metodo, importe) = cobros.first()

                val fecha = fechaDe(fila, mes)
                if (fecha == null) {
                    avisos += "«${hoja.nombre}», fila $numeroDeFila: «$nombre» no tiene " +
                        "un día que cuadre con ${etiquetaDe(mes)}."
                    return@forEachIndexed
                }

                val clienteId = clienteDe(nombre, repositorio, clientesPorNombre, clientesNuevos)
                val clave = Clave(fecha.toEpochDay(), clienteId, importe, metodo)
                val yaEstaba = existentes[clave] ?: 0
                val vistas = vistasAhora[clave] ?: 0
                vistasAhora[clave] = vistas + 1
                if (vistas < yaEstaba) {
                    repetidos++
                    return@forEachIndexed
                }

                repositorio.guardarCitaSuelta(
                    Cita(
                        clienteId = clienteId,
                        servicioId = null,
                        tituloServicio = CONCEPTO,
                        fecha = fecha.toEpochDay(),
                        horaMinutos = 0,
                        duracionMinutos = 60,
                        estado = EstadoCita.PAGADO,
                        importePrevistoCentimos = importe,
                        importeCobradoCentimos = importe,
                        metodoPago = metodo,
                        notas = NOTA,
                    )
                )
                importados++
                total += importe
            }

            if (leidos == 0) {
                vacias++
            } else {
                meses += ResumenMes(
                    hoja = hoja.nombre,
                    etiqueta = etiquetaDe(mes),
                    leidos = leidos,
                    importados = importados,
                    repetidos = repetidos,
                    totalCentimos = total,
                )
            }
        }

        return ResultadoImportacion(
            meses = meses,
            clientesNuevos = clientesNuevos.distinct(),
            vacias = vacias,
            otras = otras,
            avisos = resumir(avisos),
        )
    }

    /** ¿Es una pestaña de la plantilla? Se reconoce por su fila de títulos. */
    private fun esDeLaPlantilla(hoja: HojaXlsx): Boolean {
        val titulos = hoja.filas.firstOrNull() ?: return false
        val nombre = celda(titulos, COLUMNA_NOMBRE).uppercase(Locale.ROOT)
        val bizum = celda(titulos, COLUMNA_BIZUM).uppercase(Locale.ROOT)
        val efectivo = celda(titulos, COLUMNA_EFECTIVO).uppercase(Locale.ROOT)
        return nombre == "NOMBRE" && bizum.startsWith("BIZUM") && efectivo.startsWith("EFECTIVO")
    }

    // ------------------------------------------------------------------
    // Interpretación de la plantilla
    // ------------------------------------------------------------------

    /** El mes al que corresponde una pestaña: primero el nombre y, si falla, la celda A1. */
    private fun mesDeLaHoja(hoja: HojaXlsx): YearMonth? {
        val cabecera = hoja.filas.firstOrNull()?.firstOrNull()?.let(LectorXlsx::fechaDeTextoExcel)
        val mes = mesDelNombre(hoja.nombre) ?: cabecera?.monthValue ?: return null
        val anio = anioDelNombre(hoja.nombre) ?: cabecera?.year ?: LocalDate.now().year
        return YearMonth.of(anio, mes)
    }

    private fun mesDelNombre(nombre: String): Int? {
        val palabras = sinAcentos(nombre.lowercase(Locale.ROOT))
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
        palabras.forEach { palabra ->
            PREFIJOS_DE_MES.firstOrNull { palabra.startsWith(it.first) }?.let { return it.second }
        }
        return null
    }

    private fun anioDelNombre(nombre: String): Int? {
        val numeros = Regex("\\d+").findAll(nombre).map { it.value }.toList()
        numeros.firstOrNull { it.length == 4 && it.toInt() in 2000..2100 }?.let { return it.toInt() }
        numeros.firstOrNull { it.length == 2 }?.let { return 2000 + it.toInt() }
        return null
    }

    /** El día de la fila, montado sobre el mes de la pestaña. */
    private fun fechaDe(fila: List<String>, mes: YearMonth): LocalDate? {
        val texto = celda(fila, COLUMNA_DIA)
        if (texto.isBlank()) return null
        // Unas veces es el número del día y otras, una fecha ya completa.
        LectorXlsx.fechaDeTextoExcel(texto)?.let { return it }
        val dia = texto.replace(',', '.').toDoubleOrNull()?.toInt() ?: return null
        if (dia < 1 || dia > mes.lengthOfMonth()) return null
        return mes.atDay(dia)
    }

    /** Las formas de pago con importe que trae la fila. */
    private fun cobrosDe(fila: List<String>): List<Pair<MetodoPago, Int>> {
        val cobros = mutableListOf<Pair<MetodoPago, Int>>()
        listOf(
            COLUMNA_BIZUM to MetodoPago.BIZUM,
            COLUMNA_TARJETA to MetodoPago.TARJETA,
            COLUMNA_EFECTIVO to MetodoPago.EFECTIVO,
        ).forEach { (columna, metodo) ->
            val importe = centimosDe(celda(fila, columna))
            if (importe != null && importe != 0) cobros += metodo to importe
        }
        return cobros
    }

    /** Convierte «1.234,56 €» o «1234.56» en céntimos. */
    private fun centimosDe(texto: String): Int? {
        val limpio = texto.trim().replace("€", "").replace(" ", "")
        if (limpio.isEmpty()) return null
        val normalizado = if (limpio.contains(',')) {
            limpio.replace(".", "").replace(',', '.')
        } else {
            limpio
        }
        val valor = normalizado.toDoubleOrNull() ?: return null
        return Math.round(valor * 100).toInt()
    }

    // ------------------------------------------------------------------
    // Clientes y repetidos
    // ------------------------------------------------------------------

    /** Busca la clienta por su nombre; si no existe, la crea. */
    private suspend fun clienteDe(
        nombre: String,
        repositorio: Repositorio,
        clientesPorNombre: MutableMap<String, Long>,
        clientesNuevos: MutableList<String>,
    ): Long {
        val clave = normalizar(nombre)
        clientesPorNombre[clave]?.let { return it }
        val id = repositorio.guardarCliente(Cliente(nombre = nombre))
        clientesPorNombre[clave] = id
        clientesNuevos += nombre
        return id
    }

    private fun contarCitasIguales(citas: List<Cita>): Map<Clave, Int> {
        val cuenta = mutableMapOf<Clave, Int>()
        citas.forEach { cita ->
            val importe = cita.importeCobradoCentimos
            val metodo = cita.metodoPago
            if (cita.estado != EstadoCita.PAGADO || importe == null || metodo == null) return@forEach
            val clave = Clave(cita.fecha, cita.clienteId ?: -1L, importe, metodo)
            cuenta[clave] = (cuenta[clave] ?: 0) + 1
        }
        return cuenta
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private fun tieneDatos(hoja: HojaXlsx): Boolean =
        hoja.filas.drop(1).any { celda(it, COLUMNA_NOMBRE).isNotBlank() }

    private fun celda(fila: List<String>, columna: Int): String =
        fila.getOrNull(columna).orEmpty().trim()

    private fun normalizar(nombre: String): String =
        sinAcentos(nombre.lowercase(Locale.ROOT)).replace(Regex("\\s+"), " ").trim()

    private fun sinAcentos(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** «septiembre 2026», para poder enseñarlo en el resumen. */
    private fun etiquetaDe(mes: YearMonth): String =
        MESES[mes.monthValue - 1].replaceFirstChar { it.uppercase(Locale.forLanguageTag("es-ES")) } +
            " " + mes.year

    private fun resumir(avisos: List<String>): List<String> =
        if (avisos.size <= MAXIMO_DE_AVISOS) {
            avisos
        } else {
            avisos.take(MAXIMO_DE_AVISOS) + "… y ${avisos.size - MAXIMO_DE_AVISOS} avisos más."
        }
}
