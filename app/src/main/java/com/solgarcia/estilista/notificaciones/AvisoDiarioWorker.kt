package com.solgarcia.estilista.notificaciones

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.solgarcia.estilista.EstilistaApp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

/**
 * Avisos diarios a la hora exacta.
 *
 * Se programan con la **alarma del sistema**, no con un trabajo periódico. Es la
 * única forma de que salten a la hora y al minuto elegidos: un trabajo periódico
 * lo ejecuta el sistema «cuando le parece», y por eso llegaba tarde o no llegaba.
 *
 * Hay dos avisos independientes, cada uno con su hora:
 * - el de las citas que se han quedado sin cerrar;
 * - el de las citas de mañana que conviene recordar por WhatsApp.
 */

/**
 * Cuánto puede retrasarse la alarma del sistema y aun así considerarse «a su
 * hora». Es solo una red de seguridad: con alarmas exactas el desfase es de
 * segundos.
 */
private const val MARGEN_MINUTOS = 30L

/** Identificadores de las alarmas. La nueva sustituye siempre a la anterior. */
private const val PETICION_AVISO = 5001
private const val PETICION_RECORDATORIOS = 5003

/** Acciones con las que se avisa al receptor de que ha llegado la hora. */
private const val ACCION_AVISO = "com.solgarcia.estilista.AVISO_DIARIO"
private const val ACCION_RECORDATORIOS = "com.solgarcia.estilista.RECORDATORIOS_CITAS"

/** Deja programado el aviso diario de citas sin cerrar. */
object ProgramadorAviso {

    fun programar(context: Context, horaMinutos: Int) {
        programarAlarma(context, PETICION_AVISO, ACCION_AVISO, horaMinutos)
    }

    fun cancelar(context: Context) {
        cancelarAlarma(context, PETICION_AVISO, ACCION_AVISO)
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

        if (diaDelAviso(horaMinutos) == null) return

        val sinMarcar = repositorio.citasPendientesSinMarcar()
        if (sinMarcar.isEmpty()) return

        Notificaciones.mostrarAviso(context, sinMarcar.size)
    }
}

/** Deja programado el aviso de las citas que hay al día siguiente. */
object ProgramadorRecordatorios {

    fun programar(context: Context, horaMinutos: Int) {
        programarAlarma(context, PETICION_RECORDATORIOS, ACCION_RECORDATORIOS, horaMinutos)
    }

    fun cancelar(context: Context) {
        cancelarAlarma(context, PETICION_RECORDATORIOS, ACCION_RECORDATORIOS)
    }

    /**
     * Deja puesta la alarma del día siguiente y, si es la hora elegida, avisa
     * de las citas de mañana que todavía no se han recordado. Las que ya se
     * marcaron a mano no cuentan.
     */
    suspend fun comprobarYAvisar(context: Context) {
        val app = context.applicationContext as? EstilistaApp ?: return
        val repositorio = app.contenedor.repositorio

        val horaMinutos = repositorio.horaDeRecordatorios()
        programar(context, horaMinutos)

        // Si la alarma se retrasa y cae después de medianoche, el día del aviso
        // sigue siendo el anterior. Así se recuerdan las citas correctas.
        val dia = diaDelAviso(horaMinutos) ?: return
        val manana = dia.toEpochDay() + 1
        val pendientes = repositorio.citasPendientesSinRecordar(manana)
        if (pendientes.isEmpty()) {
            // Si ya no queda nada por recordar, no debe quedar el aviso de
            // días anteriores en la barra.
            Notificaciones.cancelarRecordatorio(context)
            return
        }

        Notificaciones.mostrarRecordatorio(context, pendientes.size)
    }
}

/** Pone la alarma para la próxima vez que llegue [horaMinutos]. */
private fun programarAlarma(
    context: Context,
    peticion: Int,
    accion: String,
    horaMinutos: Int,
) {
    val gestor = context.getSystemService(AlarmManager::class.java) ?: return

    val ahora = LocalDateTime.now()
    var objetivo = ahora.toLocalDate().atTime(horaMinutos / 60, horaMinutos % 60)
    if (!objetivo.isAfter(ahora)) objetivo = objetivo.plusDays(1)
    val momento = objetivo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val alarma = intencionDeAlarma(context, peticion, accion)
    try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || gestor.canScheduleExactAlarms()) {
            gestor.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
        } else {
            // Sin permiso para alarmas exactas, se avisa igualmente, aunque
            // el sistema podrá retrasarlo algún minuto.
            gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
        }
    } catch (_: SecurityException) {
        gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
    }
}

/** Quita la alarma indicada. */
private fun cancelarAlarma(context: Context, peticion: Int, accion: String) {
    context.getSystemService(AlarmManager::class.java)
        ?.cancel(intencionDeAlarma(context, peticion, accion))
}

private fun intencionDeAlarma(
    context: Context,
    peticion: Int,
    accion: String,
): PendingIntent {
    val intencion = Intent(context, ReceptorAviso::class.java).setAction(accion)
    return PendingIntent.getBroadcast(
        context,
        peticion,
        intencion,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/**
 * Devuelve el día al que corresponde el aviso que acaba de saltar, o null si
 * no es la hora elegida. Tiene en cuenta el cambio de medianoche: un aviso de
 * las 23:50 que llega a las 00:10 sigue perteneciendo al día anterior.
 */
private fun diaDelAviso(horaMinutos: Int): LocalDate? {
    val ahora = LocalDateTime.now()
    val minutosDeAhora = ahora.hour * 60 + ahora.minute
    val diferencia = (minutosDeAhora - horaMinutos + MINUTOS_DIA) % MINUTOS_DIA
    if (diferencia > MARGEN_MINUTOS.toInt()) return null
    return if (minutosDeAhora >= horaMinutos) {
        ahora.toLocalDate()
    } else {
        ahora.toLocalDate().minusDays(1)
    }
}

private const val MINUTOS_DIA = 24 * 60

/** Salta cuando llega la hora de cualquiera de los dos avisos. */
class ReceptorAviso : BroadcastReceiver() {

    override fun onReceive(contexto: Context, intencion: Intent) {
        val accion = intencion.action ?: return
        if (accion != ACCION_AVISO && accion != ACCION_RECORDATORIOS) return

        val pendiente = goAsync()
        val app = contexto.applicationContext as? EstilistaApp
        if (app == null) {
            pendiente.finish()
            return
        }
        app.alcance.launch {
            try {
                when (accion) {
                    ACCION_AVISO -> ProgramadorAviso.comprobarYAvisar(contexto.applicationContext)
                    ACCION_RECORDATORIOS ->
                        ProgramadorRecordatorios.comprobarYAvisar(contexto.applicationContext)
                }
            } finally {
                pendiente.finish()
            }
        }
    }
}

/**
 * Vuelve a dejar puestas las alarmas cuando el móvil se reinicia, la app se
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
                val repositorio = app.contenedor.repositorio
                ProgramadorAviso.programar(contexto.applicationContext, repositorio.horaDelAviso())
                ProgramadorRecordatorios.programar(
                    contexto.applicationContext,
                    repositorio.horaDeRecordatorios(),
                )
                // La copia de medianoche también se vuelve a programar, y si el
                // móvil estaba apagado a esa hora se hace ahora.
                ProgramadorCopia.comprobarYPedir(contexto.applicationContext)
            } finally {
                pendiente.finish()
            }
        }
    }
}
