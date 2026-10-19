package com.solgarcia.estilista.notificaciones

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.solgarcia.estilista.EstilistaApp
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

/**
 * Aviso diario a la hora exacta.
 *
 * Se programa con la **alarma del sistema**, no con un trabajo periódico. Es la
 * única forma de que salte a la hora y al minuto elegidos: un trabajo periódico
 * lo ejecuta el sistema «cuando le parece», y por eso llegaba tarde o no llegaba.
 *
 * No hay ningún límite de avisos. Cada día, a esa hora, si quedan citas sin
 * cerrar, se avisa. Y punto: no se repite a otras horas distintas de la elegida.
 */

/**
 * Cuánto puede retrasarse la alarma del sistema y aun así considerarse «a su
 * hora». Es solo una red de seguridad: con alarmas exactas el desfase es de
 * segundos.
 */
private const val MARGEN_MINUTOS = 30L

/** Identificador de la alarma. Es siempre el mismo: la nueva sustituye a la anterior. */
private const val PETICION_ALARMA = 5001

/** Acción con la que se avisa al receptor de que ha llegado la hora. */
private const val ACCION_AVISO = "com.solgarcia.estilista.AVISO_DIARIO"

/** Deja programado el aviso diario. */
object ProgramadorAviso {

    /**
     * Pone la alarma para la próxima vez que llegue [horaMinutos] (minutos desde
     * medianoche). Si esa hora ya pasó hoy, se pone para mañana.
     */
    fun programar(context: Context, horaMinutos: Int) {
        val gestor = context.getSystemService(AlarmManager::class.java) ?: return

        val ahora = LocalDateTime.now()
        var objetivo = ahora.toLocalDate().atTime(horaMinutos / 60, horaMinutos % 60)
        if (!objetivo.isAfter(ahora)) objetivo = objetivo.plusDays(1)
        val momento = objetivo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarma = intencionDeAviso(context)
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || gestor.canScheduleExactAlarms()) {
                gestor.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
            } else {
                // Sin permiso para alarmas exactas, se avisa igualmente, aunque
                // el sistema podrá retrasarlo algún minuto.
                gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
            }
        } catch (e: SecurityException) {
            gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
        }
    }

    /** Quita la alarma. */
    fun cancelar(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(intencionDeAviso(context))
    }

    /**
     * Se llama cuando salta la alarma: deja puesta la del día siguiente y, si
     * es la hora elegida y quedan citas sin marcar, avisa.
     */
    suspend fun comprobarYAvisar(context: Context) {
        val app = context.applicationContext as? EstilistaApp ?: return
        val repositorio = app.contenedor.repositorio

        val horaMinutos = repositorio.horaDelAviso()

        // La siguiente alarma se deja puesta siempre, pase lo que pase.
        programar(context, horaMinutos)

        // Solo se avisa si de verdad es la hora elegida.
        val ahora = LocalDateTime.now()
        val minutosDeAhora = ahora.hour * 60 + ahora.minute
        val diferencia = minutosDeAhora - horaMinutos
        if (diferencia < 0 || diferencia > MARGEN_MINUTOS) return

        val sinMarcar = repositorio.citasPendientesSinMarcar()
        if (sinMarcar.isEmpty()) return

        Notificaciones.mostrarAviso(context, sinMarcar.size)
    }

    private fun intencionDeAviso(context: Context): PendingIntent {
        val intencion = Intent(context, ReceptorAviso::class.java).setAction(ACCION_AVISO)
        return PendingIntent.getBroadcast(
            context,
            PETICION_ALARMA,
            intencion,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** Salta cuando llega la hora del aviso. */
class ReceptorAviso : BroadcastReceiver() {

    override fun onReceive(contexto: Context, intencion: Intent) {
        if (intencion.action != ACCION_AVISO) return

        val pendiente = goAsync()
        val app = contexto.applicationContext as? EstilistaApp
        if (app == null) {
            pendiente.finish()
            return
        }
        app.alcance.launch {
            try {
                ProgramadorAviso.comprobarYAvisar(contexto.applicationContext)
            } finally {
                pendiente.finish()
            }
        }
    }
}

/**
 * Vuelve a dejar puesta la alarma cuando el móvil se reinicia, la app se
 * actualiza o cambia la hora del sistema: el sistema borra las alarmas en
 * esos casos.
 */
class ReceptorArranque : BroadcastReceiver() {

    override fun onReceive(contexto: Context, intencion: Intent) {
        val pendiente = goAsync()
        val app = contexto.applicationContext as? EstilistaApp
        if (app == null) {
            pendiente.finish()
            return
        }
        app.alcance.launch {
            try {
                val hora = app.contenedor.repositorio.horaDelAviso()
                ProgramadorAviso.programar(contexto.applicationContext, hora)
                // La copia de medianoche también se vuelve a programar, y si el
                // móvil estaba apagado a esa hora se hace ahora.
                ProgramadorCopia.comprobarYPedir(contexto.applicationContext)
            } finally {
                pendiente.finish()
            }
        }
    }
}
