package com.solgarcia.estilista.util

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Deja apuntado en un fichero cuándo se abre, se cierra y se destruye la
 * pantalla principal de la aplicación.
 *
 * Sirve para saber qué ha pasado cuando alguien dice "se me ha cerrado sola":
 * si el fichero acaba en "en segundo plano" y no hay nada más, el sistema mató
 * el proceso (falta de memoria, por ejemplo). Si aparece "cerrada", es que algo
 * ha salido de la pantalla a propósito. Todo se enseña en Ajustes.
 */
object RegistroVida {

    private const val NOMBRE = "vida.txt"
    private const val MAX_LINEAS = 80

    fun instalar(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {

            override fun onActivityCreated(activity: Activity, estado: Bundle?) =
                apuntar(app, activity, "pantalla creada")

            override fun onActivityStarted(activity: Activity) =
                apuntar(app, activity, "pantalla visible")

            override fun onActivityResumed(activity: Activity) =
                apuntar(app, activity, "en primer plano")

            override fun onActivityPaused(activity: Activity) = Unit

            override fun onActivityStopped(activity: Activity) =
                apuntar(app, activity, "en segundo plano")

            override fun onActivitySaveInstanceState(activity: Activity, estado: Bundle) = Unit

            override fun onActivityDestroyed(activity: Activity) =
                apuntar(
                    app,
                    activity,
                    if (activity.isFinishing) {
                        "cerrada a propósito"
                    } else {
                        "destruida por el sistema"
                    },
                )
        })
    }

    private fun apuntar(app: Application, actividad: Activity, texto: String) {
        try {
            val fichero = File(app.filesDir, NOMBRE)
            val anteriores = if (fichero.exists()) fichero.readLines() else emptyList()
            val nuevas = (anteriores + linea(actividad, texto)).takeLast(MAX_LINEAS)
            fichero.writeText(nuevas.joinToString("\n"))
        } catch (_: Throwable) {
            // Si no se puede escribir, no pasa nada: es solo información de apoyo.
        }
    }

    private fun linea(actividad: Activity, texto: String): String {
        val hora = SimpleDateFormat("dd/MM HH:mm:ss", Locale.ROOT).format(Date())
        return "$hora · ${actividad.javaClass.simpleName} · $texto"
    }

    /** Devuelve el registro de vida, o null si todavía no hay nada apuntado. */
    fun leer(context: Context): String? =
        File(context.filesDir, NOMBRE).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }

    fun borrar(context: Context) {
        File(context.filesDir, NOMBRE).delete()
    }
}
