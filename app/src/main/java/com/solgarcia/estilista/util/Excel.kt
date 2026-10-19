package com.solgarcia.estilista.util

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Una pestaña del libro: su nombre y las filas que contiene. */
data class HojaExcel(
    val nombre: String,
    val filas: List<List<Any?>>,
)

/**
 * Escribe un libro de Excel (.xlsx) sin depender de ninguna librería externa.
 * Un archivo .xlsx no es más que un ZIP con varios XML dentro, así que se
 * construye a mano. Los valores numéricos se escriben como números y el resto
 * como texto, de modo que Excel y LibreOffice lo abren sin problemas.
 */
object Excel {

    fun escribir(destino: File, hojas: List<HojaExcel>) {
        require(hojas.isNotEmpty()) { "El libro debe tener al menos una hoja" }

        destino.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(destino))).use { zip ->
            zip.entrada("[Content_Types].xml", tiposDeContenido(hojas.size))
            zip.entrada("_rels/.rels", relacionesRaiz())
            zip.entrada("xl/workbook.xml", libro(hojas))
            zip.entrada("xl/_rels/workbook.xml.rels", relacionesDelLibro(hojas.size))
            hojas.forEachIndexed { indice, hoja ->
                zip.entrada("xl/worksheets/sheet${indice + 1}.xml", hojaXml(hoja))
            }
        }
    }

    private fun tiposDeContenido(numeroHojas: Int): String = buildString {
        append(cabecera())
        append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        append(
            "<Override PartName=\"/xl/workbook.xml\" " +
                "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
        )
        repeat(numeroHojas) { indice ->
            append(
                "<Override PartName=\"/xl/worksheets/sheet${indice + 1}.xml\" " +
                    "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            )
        }
        append("</Types>")
    }

    private fun relacionesRaiz(): String = buildString {
        append(cabecera())
        append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        append(
            "<Relationship Id=\"rId1\" " +
                "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" " +
                "Target=\"xl/workbook.xml\"/>"
        )
        append("</Relationships>")
    }

    private fun libro(hojas: List<HojaExcel>): String = buildString {
        append(cabecera())
        append(
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
                "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
        )
        append("<sheets>")
        hojas.forEachIndexed { indice, hoja ->
            append(
                "<sheet name=\"${escapar(nombreDeHoja(hoja.nombre))}\" " +
                    "sheetId=\"${indice + 1}\" r:id=\"rId${indice + 1}\"/>"
            )
        }
        append("</sheets></workbook>")
    }

    private fun relacionesDelLibro(numeroHojas: Int): String = buildString {
        append(cabecera())
        append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        repeat(numeroHojas) { indice ->
            append(
                "<Relationship Id=\"rId${indice + 1}\" " +
                    "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" " +
                    "Target=\"worksheets/sheet${indice + 1}.xml\"/>"
            )
        }
        append("</Relationships>")
    }

    private fun hojaXml(hoja: HojaExcel): String = buildString {
        append(cabecera())
        append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        append("<sheetData>")
        hoja.filas.forEachIndexed { fila, celdas ->
            val numeroFila = fila + 1
            append("<row r=\"$numeroFila\">")
            celdas.forEachIndexed { columna, valor ->
                if (valor == null) return@forEachIndexed
                val referencia = letraColumna(columna) + numeroFila
                when (valor) {
                    is Number -> append("<c r=\"$referencia\"><v>${numeroATexto(valor)}</v></c>")
                    is Boolean -> append(
                        "<c r=\"$referencia\" t=\"b\"><v>${if (valor) 1 else 0}</v></c>"
                    )
                    else -> append(
                        "<c r=\"$referencia\" t=\"inlineStr\"><is>" +
                            "<t xml:space=\"preserve\">${escapar(valor.toString())}</t>" +
                            "</is></c>"
                    )
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun numeroATexto(numero: Number): String = when (numero) {
        is Int, is Long, is Short, is Byte -> numero.toString()
        else -> java.math.BigDecimal(numero.toDouble())
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .toPlainString()
    }

    private fun letraColumna(indice: Int): String {
        var valor = indice
        val texto = StringBuilder()
        while (valor >= 0) {
            texto.insert(0, ('A' + (valor % 26)))
            valor = valor / 26 - 1
        }
        return texto.toString()
    }

    private fun nombreDeHoja(nombre: String): String =
        nombre.replace(Regex("[\\\\/\\[\\]:*?]"), " ").take(31).ifBlank { "Hoja" }

    private fun escapar(texto: String): String = texto
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun cabecera(): String = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    private fun ZipOutputStream.entrada(nombre: String, contenido: String) {
        putNextEntry(ZipEntry(nombre))
        write(contenido.toByteArray(Charsets.UTF_8))
        closeEntry()
    }
}
