package com.solgarcia.estilista.notificaciones

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.CopiaDrive
import com.solgarcia.estilista.datos.ResultadoCopia
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

/**
 * Copia diaria del libro en Google Drive, a medianoche.
 *
 * La hora la marca la **alarma exacta del sistema**, igual que el aviso de las
 * citas: así salta a las 00:00 y no «cuando le parece». La copia en sí la hace
 * un trabajo de WorkManager, que es el que sabe esperar a tener internet y
 * reintentar si la subida falla.
 *
 * No se copia dos veces el mismo día: si ya hay copia de hoy, no se repite.
 */

/** Deja programada la copia de medianoche. */
object ProgramadorCopia {

    /** Identificador de la alarma: siempre el mismo, la nueva sustituye a la anterior. */
    private const val PETICION_ALARMA = 5002

    /** Acción con la que se avisa al receptor de que es medianoche. */
    const val ACCION_COPIA = "com.solgarcia.estilista.COPIA_DIARIA"

    /** Nombre del trabajo de subida. */
    private const val TRABAJO = "copia_drive"

    /** Reintentos de la subida antes de avisar de que ha fallado. */
    const val INTENTOS_MAXIMOS = 3

    /** Pone la alarma para la próxima medianoche. */
    fun programar(context: Context) {
        val gestor = context.getSystemService(AlarmManager::class.java) ?: return

        val ahora = LocalDateTime.now()
        var objetivo = ahora.toLocalDate().atStartOfDay()
        if (!objetivo.isAfter(ahora)) objetivo = objetivo.plusDays(1)
        val momento = objetivo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarma = intencion(context)
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || gestor.canScheduleExactAlarms()) {
                gestor.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
            } else {
                gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
            }
        } catch (e: SecurityException) {
            gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, alarma)
        }
    }

    /** Quita la alarma (cuando se desactiva la copia automática). */
    fun cancelar(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(intencion(context))
    }

    /**
     * Se llama al llegar la medianoche y también al abrir la app o al encender
     * el móvil: deja puesta la alarma de mañana y pide la copia si toca.
     */
    suspend fun comprobarYPedir(context: Context) {
        val app = context.applicationContext as? EstilistaApp ?: return
        val repositorio = app.contenedor.repositorio

        if (!repositorio.copiaActiva()) {
            cancelar(context)
            return
        }
        programar(context)
        if (yaSeHaCopiadoHoy(repositorio.ultimaCopia())) return
        pedirCopia(context)
    }

    /** Pide al sistema que haga la copia en cuanto haya internet. */
    fun pedirCopia(context: Context) {
        val peticion = OneTimeWorkRequestBuilder<TrabajoCopia>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            TRABAJO,
            // Si ya hay una copia esperando o en marcha, se deja esa: no se
            // interrumpe una subida a medias.
            ExistingWorkPolicy.KEEP,
            peticion,
        )
    }

    /** ¿La última copia es de hoy? Sirve para no repetirla. */
    fun yaSeHaCopiadoHoy(ultima: Long): Boolean =
        ultima > 0 && Instant.ofEpochMilli(ultima)
            .atZone(ZoneId.systemDefault())
            .toLocalDate() == LocalDate.now()

    private fun intencion(context: Context): PendingIntent {
        val intencion = Intent(context, ReceptorCopia::class.java).setAction(ACCION_COPIA)
        return PendingIntent.getBroadcast(
            context,
            PETICION_ALARMA,
            intencion,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** Salta cuando llega la medianoche. */
class ReceptorCopia : BroadcastReceiver() {

    override fun onReceive(contexto: Context, intencion: Intent) {
        if (intencion.action != ProgramadorCopia.ACCION_COPIA) return

        val pendiente = goAsync()
        val app = contexto.applicationContext as? EstilistaApp
        if (app == null) {
            pendiente.finish()
            return
        }
        app.alcance.launch {
            try {
                ProgramadorCopia.comprobarYPedir(contexto.applicationContext)
            } finally {
                pendiente.finish()
            }
        }
    }
}

/** La subida del libro a Drive, con reintentos si no hay internet o falla. */
class TrabajoCopia(
    contexto: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? EstilistaApp ?: return Result.failure()
        val repositorio = app.contenedor.repositorio

        if (!repositorio.copiaActiva()) return Result.success()
        // Puede que se haya copiado ya a mano mientras esperaba el turno.
        if (ProgramadorCopia.yaSeHaCopiadoHoy(repositorio.ultimaCopia())) return Result.success()

        return when (val resultado = CopiaDrive.copiar(applicationContext, repositorio)) {
            is ResultadoCopia.Hecha -> Result.success()
            is ResultadoCopia.Fallo -> {
                if (runAttemptCount < ProgramadorCopia.INTENTOS_MAXIMOS) {
                    Result.retry()
                } else {
                    Notificaciones.mostrarFalloDeCopia(applicationContext, resultado.motivo)
                    Result.failure()
                }
            }
        }
    }
}
