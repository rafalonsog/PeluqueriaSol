package com.solgarcia.estilista.util

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Guarda en un fichero interno la traza del último fallo de la aplicación.
 *
 * Sirve para poder ver qué ha pasado si la app se cierra sola, sin necesidad
 * de conectar el móvil al ordenador: el texto se enseña en Ajustes.
 */
object RegistroFallos {

    private const val NOMBRE = "ultimo_fallo.txt"

    /** Engancha el registro al manejador de fallos del sistema. */
    fun instalar(context: Context) {
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { hilo, fallo ->
            try {
                apuntar(context, hilo, fallo)
            } catch (_: Throwable) {
                // Si ni siquiera se puede escribir, no pasa nada: manda el manejador anterior.
            }
            anterior?.uncaughtException(hilo, fallo)
        }
    }

    private fun apuntar(context: Context, hilo: Thread, fallo: Throwable) {
        val traza = StringWriter().also { fallo.printStackTrace(PrintWriter(it)) }.toString()
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.ROOT).format(Date())
        File(context.filesDir, NOMBRE).writeText("$fecha\nHilo: ${hilo.name}\n\n$traza")
    }

    /** Devuelve el texto del último fallo, o null si no ha habido ninguno. */
    fun leer(context: Context): String? =
        File(context.filesDir, NOMBRE).takeIf { it.exists() }?.readText()

    fun borrar(context: Context) {
        File(context.filesDir, NOMBRE).delete()
    }
}
