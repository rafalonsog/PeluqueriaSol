package com.solgarcia.estilista.util

import java.text.Normalizer
import java.util.Locale

/**
 * Limpieza del texto que se escribe en el campo de dirección.
 *
 * Nominatim entiende bien una dirección normal, pero se pierde cuando se añaden
 * el piso, la puerta o abreviaturas como «C/». Estas funciones dejan la consulta
 * en la forma más sencilla posible antes de buscarla. No tocan la dirección que
 * se guarda: solo se usan para pedir sugerencias.
 */

private val PAIS_FINAL = Regex("(?i)[,\\s]+(?:españa|espana|spain)\\s*$")

private val ABREVIATURAS = listOf(
    Regex("(?i)(?<![\\p{L}])c\\s*/\\s*") to "Calle ",
    Regex("(?i)(?<![\\p{L}])c\\.\\s+") to "Calle ",
    Regex("(?i)(?<![\\p{L}])cl\\.\\s*") to "Calle ",
    Regex("(?i)(?<![\\p{L}])avda\\.?\\s+") to "Avenida ",
    Regex("(?i)(?<![\\p{L}])av\\.\\s+") to "Avenida ",
    Regex("(?i)(?<![\\p{L}])pza\\.?\\s+") to "Plaza ",
    Regex("(?i)(?<![\\p{L}])pl\\.\\s+") to "Plaza ",
    Regex("(?i)(?<![\\p{L}])ctra\\.?\\s+") to "Carretera ",
    Regex("(?i)(?<![\\p{L}])gta\\.?\\s+") to "Glorieta ",
    Regex("(?i)(?<![\\p{L}])p\\.?\\s*[º°]\\s*") to "Paseo ",
    Regex("(?i)(?<![\\p{L}])urb\\.?\\s+") to "Urbanización ",
    Regex("(?i)(?<![\\p{L}])pol\\.?\\s+") to "Polígono ",
    Regex("(?i)(?<![\\p{L}])b[º°]\\.?\\s*") to "Barrio ",
    Regex("(?i)\\b(?:n[º°o]\\.?|núm\\.?|num\\.?)\\s*(?=\\d)") to "",
    Regex("(?i)\\bs\\s*/\\s*n\\b") to "",
)

private const val PISO =
    "(?:bajo|baja|entresuelo|entreplanta|principal|ático|atico|sótano|sotano|" +
        "planta|piso|puerta|portal|escalera|esc\\.?|bloque|torre|" +
        "izq\\.?|izquierda|dcha\\.?|derecha|drcha\\.?|interior|exterior|ext\\.?)" +
        "(?![\\p{L}])"

private const val NUMERO_PISO =
    "\\d{1,2}\\s*[ºª°]\\s*(?:[a-z](?=\\s|,|$)|izq\\.?(?=\\s|,|$)|" +
        "izquierda(?=\\s|,|$)|dcha\\.?(?=\\s|,|$)|derecha(?=\\s|,|$)|" +
        "drcha\\.?(?=\\s|,|$))?"

private val SEGMENTO_PISO = Regex(
    "(?i)^\\s*(?:$PISO(?:\\s+(?:n[º°o.]?\\s*)?[\\p{L}0-9ºª°/-]" +
        "{1,3}(?![\\p{L}0-9]))?" +
        "|$NUMERO_PISO|s\\s*/\\s*n|[a-z]\\s*$)\\s*(?:[,;.-]\\s*)?",
)

private val PISO_EN_CALLE = Regex(
    "(?i)(?<=\\d)\\s+(?:$NUMERO_PISO" +
        "|$PISO(?:\\s+(?:n[º°o.]?\\s*)?[\\p{L}0-9ºª°/-]{1,3})?" +
        "|[a-z])(?=\\s|,|$)",
)

private val NUMERO_PORTAL = Regex(
    "(?i)\\s+\\d{1,4}\\s*(?:bis|duplicado|dup\\.?)?\\s*[a-z]?\\s*$",
)

private val PORTAL_SUELTO = Regex(
    "(?i)\\d{1,4}\\s*(?:bis|duplicado|dup\\.?)?\\s*[a-z]?",
)

private val ESPACIOS = Regex("\\s+")
private val COMAS = Regex("\\s*,\\s*")

/**
 * Deja la consulta en la forma que mejor entiende el buscador:
 * quita el país, amplía abreviaturas y elimina piso, puerta y escalera.
 */
internal fun limpiarDireccion(consulta: String): String {
    var texto = consulta.trim()
    texto = PAIS_FINAL.replace(texto, "")
    for ((patron, reemplazo) in ABREVIATURAS) {
        texto = patron.replace(texto, reemplazo)
    }
    texto = quitarPisos(texto)
    texto = COMAS.replace(texto, ", ")
    texto = ESPACIOS.replace(texto, " ").trim().trim(',', ';', '.')
    return texto
}

private fun quitarPisos(texto: String): String {
    val partes = texto.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (partes.isEmpty()) return texto

    val primera = quitarPisoEnCalle(partes.first()).trim()
    val resto = partes.drop(1).mapNotNull { parte ->
        quitarPisoDeParte(parte).takeIf { it.isNotBlank() }
    }
    return (listOf(primera.ifBlank { partes.first() }) + resto).joinToString(", ")
}

/**
 * Quita «3ºB», «bajo», «2ª planta»… cuando van detrás del número de la calle.
 * Se exige que haya un número delante para no tocar nombres como «Calle Baja».
 */
private fun quitarPisoEnCalle(texto: String): String {
    var anterior: String
    var actual = texto
    do {
        anterior = actual
        actual = PISO_EN_CALLE.replace(actual, "")
    } while (actual != anterior)
    return actual
}

/**
 * Quita el piso de una parte suelta: «3ºB», «3º izq», «bajo», «planta 2»…
 * Si después de quitarlo queda algo (por ejemplo «3ºB Madrid»), se conserva.
 */
private fun quitarPisoDeParte(parte: String): String {
    var anterior: String
    var actual = parte
    do {
        anterior = actual
        actual = SEGMENTO_PISO.replaceFirst(actual, "").trim()
    } while (actual != anterior)
    return actual.trim()
}

/**
 * Devuelve la misma dirección sin el número de portal, o null si no se puede
 * quitar con seguridad. Sirve como último intento para, al menos, encontrar la
 * calle cuando el número no existe en los mapas.
 */
internal fun sinNumeroDePortal(consulta: String): String? {
    val partes = consulta.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (partes.isEmpty()) return null

    val primeraSinPortal = NUMERO_PORTAL.replace(partes.first(), "").trim()
    val resultado = if (primeraSinPortal.length >= 6 && primeraSinPortal != partes.first()) {
        listOf(primeraSinPortal) + partes.drop(1)
    } else {
        val indice = partes.indexOfFirst { parte -> parte.matches(PORTAL_SUELTO) }
        if (indice <= 0) return null
        partes.filterIndexed { posicion, _ -> posicion != indice }
    }

    val texto = resultado.joinToString(", ").trim().trim(',')
    return texto.takeIf { it.length >= 6 && it != consulta }
}

/** Texto comparable para no repetir la misma sugerencia dos veces. */
internal fun normalizarTextoDireccion(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

/** Quita el país final y deja el texto presentable en la lista. */
internal fun limpiarTextoMostrado(texto: String): String =
    PAIS_FINAL.replace(texto, "")
        .let { COMAS.replace(it, ", ") }
        .let { ESPACIOS.replace(it, " ") }
        .trim()
        .trim(',', ';', '.')
