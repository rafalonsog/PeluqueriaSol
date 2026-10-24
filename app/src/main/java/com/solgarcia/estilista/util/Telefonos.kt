package com.solgarcia.estilista.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Cómo está el teléfono de una clienta para poder enviarle un WhatsApp.
 *
 * La regla es estricta a propósito: el número tiene que llevar el prefijo
 * internacional escrito con «+» o «00». No se añade «+34» por su cuenta, porque
 * un número de nueve cifras también podría ser de otro país.
 */
sealed class EstadoTelefono {
    data object SinTelefono : EstadoTelefono()
    data class FaltaPrefijo(val numero: String) : EstadoTelefono()
    data class Invalido(val texto: String) : EstadoTelefono()
    data class Valido(val numero: String) : EstadoTelefono()
}

fun estadoTelefono(telefono: String?): EstadoTelefono {
    val texto = telefono?.trim().orEmpty()
    if (texto.isEmpty()) return EstadoTelefono.SinTelefono

    // Se admiten espacios, puntos, guiones y paréntesis al escribirlo, pero no
    // letras ni otros símbolos.
    val compacto = texto.replace(Regex("[\\s().-]"), "")
    if (!compacto.matches(Regex("\\+?\\d+"))) return EstadoTelefono.Invalido(texto)

    val tienePrefijo = compacto.startsWith("+") || compacto.startsWith("00")
    val digitos = compacto.removePrefix("+").removePrefix("00")

    if (!tienePrefijo) {
        return if (digitos.length == 9) {
            EstadoTelefono.FaltaPrefijo(digitos)
        } else {
            EstadoTelefono.Invalido(texto)
        }
    }

    return if (digitos.length in 10..15) {
        EstadoTelefono.Valido(digitos)
    } else {
        EstadoTelefono.Invalido(texto)
    }
}

/** El número español de nueve cifras con el prefijo que le falta. */
fun conPrefijoEspana(numero: String): String = "+34$numero"

/** Enlace que abre WhatsApp con el mensaje ya escrito. */
fun enlaceWhatsApp(numero: String, mensaje: String): String =
    "https://wa.me/$numero?text=${Uri.encode(mensaje)}"

/**
 * Abre WhatsApp normal con el mensaje ya escrito. Si no está instalado,
 * devuelve false y no se marca la cita como recordada.
 */
fun abrirWhatsApp(context: Context, numero: String, mensaje: String): Boolean {
    // Se usa WhatsApp normal, no el navegador ni WhatsApp Business.
    if (context.packageManager.getLaunchIntentForPackage(PAQUETE_WHATSAPP) == null) {
        return false
    }
    val intencion = Intent(Intent.ACTION_VIEW, Uri.parse(enlaceWhatsApp(numero, mensaje))).apply {
        setPackage(PAQUETE_WHATSAPP)
    }
    if (context !is Activity) {
        intencion.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intencion)
        true
    } catch (_: Exception) {
        false
    }
}

/** Texto exacto del recordatorio que se envía a cada clienta. */
fun mensajeRecordatorio(nombre: String, hora: String): String =
    "Hola $nombre, te recuerdo la cita de peluquería para mañana a las $hora. " +
        "Avísame si hace falta cancelarla o moverla"

private const val PAQUETE_WHATSAPP = "com.whatsapp"
