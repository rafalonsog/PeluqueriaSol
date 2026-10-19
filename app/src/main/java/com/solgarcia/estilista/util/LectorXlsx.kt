package com.solgarcia.estilista.util

import android.util.Xml
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream
import org.xmlpull.v1.XmlPullParser

/**
 * Una pestaña de un libro de Excel: su nombre y sus filas.
 * Las celdas vienen siempre como texto y las vacías, como cadena vacía.
 */
data class HojaXlsx(
    val nombre: String,
    val filas: List<List<String>>,
)

/**
 * Lee un libro de Excel (.xlsx) sin depender de ninguna librería externa.
 *
 * Un .xlsx no es más que un ZIP con varios XML dentro. De todo el libro solo
 * hacen falta los textos compartidos, la lista de pestañas y el contenido de
 * cada una. Los números se devuelven tal cual los guarda Excel: las fechas,
 * por ejemplo, vienen como un número de días, y para eso está
 * [fechaDeTextoExcel].
 */
object LectorXlsx {

    private const val RUTA_TEXTOS = "xl/sharedStrings.xml"
    private const val RUTA_LIBRO = "xl/workbook.xml"
    private const val RUTA_RELACIONES = "xl/_rels/workbook.xml.rels"
    private const val CARPETA_HOJAS = "xl/worksheets/"

    /** Primer año y último que se aceptan como fecha de Excel. */
    private const val SERIAL_MINIMO = 20_000.0
    private const val SERIAL_MAXIMO = 80_000.0

    /** Columnas que se consideran «de datos» para saber dónde acaba la tabla. */
    private const val COLUMNAS_DE_DATOS = 5

    /** Tope de filas, por si una hoja trae fórmulas hasta el infinito. */
    private const val MAXIMO_DE_FILAS = 20_000

    /** Devuelve todas las pestañas del libro, en el orden en que se ven. */
    fun leer(origen: InputStream): List<HojaXlsx> {
        val partes = extraer(origen)
        val textos = partes[RUTA_TEXTOS]?.let(::leerTextosCompartidos).orEmpty()
        val hojas = leerNombreDeHojas(partes[RUTA_LIBRO], partes[RUTA_RELACIONES])

        return hojas.mapNotNull { (nombre, ruta) ->
            partes[ruta]?.let { contenido -> HojaXlsx(nombre, leerCeldas(contenido, textos)) }
        }
    }

    /**
     * Si el número guardado en la celda es una fecha, la devuelve; si no, nada.
     * Se distingue del resto de números porque las fechas de Excel son días
     * contados desde 1900 y siempre caen en un rango muy alto.
     */
    fun fechaDeNumeroExcel(valor: Double): LocalDate? {
        if (valor < SERIAL_MINIMO || valor > SERIAL_MAXIMO) return null
        return LocalDate.of(1899, 12, 30).plusDays(valor.toLong())
    }

    /** Igual que [fechaDeNumeroExcel], pero a partir del texto de una celda. */
    fun fechaDeTextoExcel(texto: String): LocalDate? =
        texto.trim().replace(',', '.').toDoubleOrNull()?.let(::fechaDeNumeroExcel)

    // ------------------------------------------------------------------
    // ZIP
    // ------------------------------------------------------------------

    /** Descomprime solo las partes del libro que hacen falta. */
    private fun extraer(origen: InputStream): Map<String, ByteArray> {
        val partes = mutableMapOf<String, ByteArray>()
        ZipInputStream(origen.buffered()).use { zip ->
            var entrada = zip.nextEntry
            while (entrada != null) {
                val nombre = entrada.name
                if (interesa(nombre)) {
                    val buffer = ByteArrayOutputStream()
                    val trozo = ByteArray(8 * 1024)
                    while (true) {
                        val leidos = zip.read(trozo)
                        if (leidos <= 0) break
                        buffer.write(trozo, 0, leidos)
                    }
                    partes[nombre] = buffer.toByteArray()
                }
                zip.closeEntry()
                entrada = zip.nextEntry
            }
        }
        return partes
    }

    private fun interesa(nombre: String): Boolean =
        nombre == RUTA_TEXTOS || nombre == RUTA_LIBRO || nombre == RUTA_RELACIONES ||
            (nombre.startsWith(CARPETA_HOJAS) && nombre.endsWith(".xml"))

    // ------------------------------------------------------------------
    // XML
    // ------------------------------------------------------------------

    private fun analizador(datos: ByteArray): XmlPullParser =
        Xml.newPullParser().apply { setInput(datos.inputStream(), "UTF-8") }

    /**
     * Lee un atributo por su nombre, tanto si el XML lo escribe suelto
     * (`name`) como si lleva prefijo (`r:id`).
     */
    private fun atributo(parser: XmlPullParser, nombre: String): String? {
        for (indice in 0 until parser.attributeCount) {
            val suyo = parser.getAttributeName(indice)
            if (suyo == nombre || suyo.endsWith(":$nombre")) return parser.getAttributeValue(indice)
        }
        return null
    }

    /** Textos compartidos: los que se repiten en muchas celdas. */
    private fun leerTextosCompartidos(datos: ByteArray): List<String> {
        val textos = mutableListOf<String>()
        val parser = analizador(datos)
        var dentroDeTexto = false
        var actual = StringBuilder()
        var evento = parser.eventType

        while (evento != XmlPullParser.END_DOCUMENT) {
            when (evento) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> actual = StringBuilder()
                    "t" -> dentroDeTexto = true
                }

                XmlPullParser.TEXT -> if (dentroDeTexto) actual.append(parser.text)

                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> dentroDeTexto = false
                    "si" -> textos += actual.toString()
                }
            }
            evento = parser.next()
        }
        return textos
    }

    /** Nombre de cada pestaña y el archivo XML donde está su contenido. */
    private fun leerNombreDeHojas(
        libro: ByteArray?,
        relaciones: ByteArray?,
    ): List<Pair<String, String>> {
        val destinos = mutableMapOf<String, String>()
        if (relaciones != null) {
            val parser = analizador(relaciones)
            var evento = parser.eventType
            while (evento != XmlPullParser.END_DOCUMENT) {
                if (evento == XmlPullParser.START_TAG && parser.name == "Relationship") {
                    val id = atributo(parser, "Id")
                    val destino = atributo(parser, "Target")
                    if (id != null && destino != null) destinos[id] = rutaCompleta(destino)
                }
                evento = parser.next()
            }
        }

        val hojas = mutableListOf<Pair<String, String>>()
        if (libro != null) {
            val parser = analizador(libro)
            var evento = parser.eventType
            while (evento != XmlPullParser.END_DOCUMENT) {
                if (evento == XmlPullParser.START_TAG && parser.name == "sheet") {
                    val nombre = atributo(parser, "name") ?: "Hoja"
                    val destino = atributo(parser, "id")?.let { destinos[it] }
                    if (destino != null) hojas += nombre to destino
                }
                evento = parser.next()
            }
        }
        return hojas
    }

    private fun rutaCompleta(destino: String): String = when {
        destino.startsWith("/") -> destino.removePrefix("/")
        destino.startsWith("xl/") -> destino
        else -> "xl/$destino"
    }

    /** Contenido de una pestaña, en filas y columnas. */
    private fun leerCeldas(datos: ByteArray, textos: List<String>): List<List<String>> {
        val celdas = mutableMapOf<Int, MutableMap<Int, String>>()
        val parser = analizador(datos)

        var fila = -1
        var columna = -1
        var ultimaColumna = -1
        var tipo: String? = null
        var valor: String? = null
        var enLinea = StringBuilder()
        var dentroDeValor = false
        var dentroDeTexto = false
        var evento = parser.eventType

        while (evento != XmlPullParser.END_DOCUMENT) {
            when (evento) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> {
                        fila = atributo(parser, "r")?.toIntOrNull() ?: (fila + 1)
                        ultimaColumna = -1
                    }

                    "c" -> {
                        tipo = atributo(parser, "t")
                        valor = null
                        enLinea = StringBuilder()
                        val referencia = atributo(parser, "r")
                        if (referencia != null) {
                            columna = indiceDeColumna(referencia)
                            fila = numeroDeFila(referencia)
                        } else {
                            columna = ultimaColumna + 1
                        }
                        ultimaColumna = columna
                    }

                    "v" -> dentroDeValor = true
                    "t" -> dentroDeTexto = true
                }

                XmlPullParser.TEXT -> {
                    if (dentroDeValor) valor = (valor ?: "") + parser.text
                    if (dentroDeTexto) enLinea.append(parser.text)
                }

                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> dentroDeValor = false
                    "t" -> dentroDeTexto = false
                    "c" -> {
                        val contenido = when (tipo) {
                            "s" -> valor?.toIntOrNull()?.let { textos.getOrNull(it) }.orEmpty()
                            "inlineStr" -> enLinea.toString()
                            else -> valor.orEmpty()
                        }.trim()
                        if (columna >= 0 && fila >= 0 && contenido.isNotEmpty()) {
                            celdas.getOrPut(fila) { mutableMapOf() }[columna] = contenido
                        }
                    }
                }
            }
            evento = parser.next()
        }

        if (celdas.isEmpty()) return emptyList()
        // Las columnas de la derecha (total, gasto, beneficio) llevan fórmulas
        // hasta mucho más abajo de donde acaban los datos. Para no montar una
        // tabla enorme, se corta en la última fila que tenga algo en las
        // primeras columnas, que son las que se usan de verdad.
        val ultimaFilaDeDatos = celdas.entries
            .filter { (_, columnas) -> columnas.keys.any { it < COLUMNAS_DE_DATOS } }
            .maxOfOrNull { it.key } ?: return emptyList()
        val ultimaFila = minOf(ultimaFilaDeDatos, MAXIMO_DE_FILAS)
        val ancho = celdas.values.maxOf { suyas -> suyas.keys.max() }
        return (1..ultimaFila).map { numero ->
            val suyas = celdas[numero]
            (0..ancho).map { posicion -> suyas?.get(posicion).orEmpty() }
        }
    }

    private fun indiceDeColumna(referencia: String): Int {
        var valor = 0
        referencia.takeWhile { it.isLetter() }.uppercase().forEach { letra ->
            valor = valor * 26 + (letra - 'A' + 1)
        }
        return valor - 1
    }

    private fun numeroDeFila(referencia: String): Int =
        referencia.dropWhile { it.isLetter() }.toIntOrNull() ?: 1
}
