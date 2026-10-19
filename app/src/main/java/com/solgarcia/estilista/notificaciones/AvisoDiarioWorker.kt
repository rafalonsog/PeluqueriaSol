package com.solgarcia.estilista.notificaciones

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.util.hoyEpoch
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Comprueba si quedan citas sin cerrar y, si toca, lanza el aviso.
 *
 * El trabajo se repite cada hora en lugar de una vez al día. Así, si el móvil
 * está dormido justo a la hora elegida, el sistema lo recupera en la siguiente
 * pasada (en vez de saltarse el día entero, que es lo que ocurría antes).
 * Un ajuste guarda el último día avisado, para no repetir el mismo aviso.
 */
class AvisoDiarioWorker(
    appContext: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(appContext, parametros) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? EstilistaApp ?: return Result.success()
        val repositorio = app.contenedor.repositorio

        val horaAviso = repositorio.horaDelAviso()
        val ahora = LocalDateTime.now()
        val minutosDeAhora = ahora.hour * 60 + ahora.minute

        // Todavía no ha llegado la hora elegida: no hay nada que hacer.
        if (minutosDeAhora < horaAviso) return Result.success()

        // Ya se avisó hoy: no se repite.
        val hoy = hoyEpoch()
        if (repositorio.ultimoDiaAvisado() == hoy) return Result.success()

        val sinCerrar = repositorio.citasSinCerrarHasta(hoy)
        if (sinCerrar.isEmpty()) return Result.success()

        val mostrado = Notificaciones.mostrarAviso(applicationContext, sinCerrar.size)
        if (mostrado) repositorio.apuntarDiaAvisado(hoy)
        return Result.success()
    }
}

/** Se encarga de dejar programado el aviso diario. */
object ProgramadorAviso {

    private const val TRABAJO = "aviso_diario_cierre"

    /**
     * (Re)programa el aviso para la hora indicada, en minutos desde medianoche.
     * La primera pasada cae exactamente a esa hora y, a partir de ahí, se
     * comprueba una vez por hora.
     */
    fun programar(context: Context, horaMinutos: Int) {
        val ahora = LocalDateTime.now()
        var objetivo = ahora.toLocalDate().atTime(horaMinutos / 60, horaMinutos % 60)
        if (!objetivo.isAfter(ahora)) {
            objetivo = objetivo.plusDays(1)
        }
        val minutosHastaElAviso = Duration.between(ahora, objetivo).toMinutes().coerceAtLeast(1)

        val peticion = PeriodicWorkRequestBuilder<AvisoDiarioWorker>(1, TimeUnit.HOURS)
            .setInitialDelay(minutosHastaElAviso, TimeUnit.MINUTES)
            .build()

        try {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                TRABAJO,
                // Se cancela y se vuelve a poner, para que el cambio de hora se aplique de verdad.
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                peticion,
            )
        } catch (e: IllegalStateException) {
            // Si WorkManager no estuviera disponible, la app no debe cerrarse por esto.
        }
    }
}
