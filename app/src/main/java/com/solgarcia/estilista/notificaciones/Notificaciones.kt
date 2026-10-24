package com.solgarcia.estilista.notificaciones

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.solgarcia.estilista.MainActivity
import com.solgarcia.estilista.R

/** Aviso diario que recuerda marcar las citas que han quedado pendientes. */
object Notificaciones {

    const val CANAL_AVISO = "aviso_cierre_2"

    /** Nombre visible del canal, para no repetirlo en varios mensajes. */
    private const val NOMBRE_CANAL_AVISO = "Avisos de citas"

    /** Canal de la copia diaria: solo se usa para avisar de que ha fallado. */
    const val CANAL_COPIA = "copia_drive_1"

    /** Acción que abre la agenda con la hoja de recordatorios ya desplegada. */
    const val ACCION_ABRIR_RECORDATORIOS = "com.solgarcia.estilista.ABRIR_RECORDATORIOS"

    /**
     * Canal de las primeras versiones. Se creó sin sonido y Android no permite
     * cambiar la configuración de un canal ya existente, así que se borra y se
     * sustituye por [CANAL_AVISO].
     */
    private const val CANAL_ANTIGUO = "aviso_cierre"

    const val ID_AVISO = 1001
    const val ID_PRUEBA = 1002
    const val ID_COPIA_FALLIDA = 1003
    const val ID_RECORDATORIOS = 1004
    const val ID_PRUEBA_RECORDATORIOS = 1005

    fun crearCanal(context: Context) {
        val gestor = context.getSystemService(NotificationManager::class.java) ?: return

        // El canal viejo se retira para que no quede duplicado en los ajustes.
        gestor.deleteNotificationChannel(CANAL_ANTIGUO)

        val sonido = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI

        gestor.createNotificationChannel(
            nuevoCanal(
                id = CANAL_AVISO,
                nombre = NOMBRE_CANAL_AVISO,
                descripcion = "Recuerda cerrar las citas del día y avisar de las de mañana",
                sonido = sonido,
            )
        )
        gestor.createNotificationChannel(
            nuevoCanal(
                id = CANAL_COPIA,
                nombre = "Copia en Drive",
                descripcion = "Avisa si la copia diaria en Google Drive no se ha podido hacer",
                sonido = sonido,
            )
        )
    }

    private fun nuevoCanal(
        id: String,
        nombre: String,
        descripcion: String,
        sonido: Uri,
    ): NotificationChannel = NotificationChannel(
        id,
        nombre,
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        description = descripcion
        enableVibration(true)
        enableLights(true)
        setShowBadge(true)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        setSound(
            sonido,
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
    }

    /**
     * Explica por qué el aviso podría salir sin sonido, o null si el canal está
     * bien configurado. Sirve para avisar en Ajustes sin tener que adivinar.
     */
    fun motivoSinSonido(context: Context): String? {
        val audio = context.getSystemService(AudioManager::class.java)
        if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return "El móvil está en silencio o en vibración, así que el aviso no suena."
        }
        val gestor = context.getSystemService(NotificationManager::class.java) ?: return null
        val canal = gestor.getNotificationChannel(CANAL_AVISO) ?: return null
        return when {
            canal.importance == NotificationManager.IMPORTANCE_NONE ->
                "Los avisos de la app están bloqueados en los ajustes del móvil."
            canal.importance <= NotificationManager.IMPORTANCE_LOW ->
                "El canal «$NOMBRE_CANAL_AVISO» está en silencio. Ábrelo en los ajustes " +
                    "del móvil y ponle importancia alta."
            canal.sound == null ->
                "El canal «$NOMBRE_CANAL_AVISO» no tiene tono elegido. Ábrelo en los " +
                    "ajustes del móvil y elige un sonido."
            else -> null
        }
    }

    /** Devuelve si el usuario tiene permitido ver los avisos. */
    fun permisoConcedido(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

    /** Lanza el aviso de citas sin marcar. Devuelve si se ha podido mostrar. */
    fun mostrarAviso(context: Context, cuantas: Int): Boolean {
        val texto = if (cuantas == 1) {
            "Te queda 1 cita sin marcar"
        } else {
            "Te quedan $cuantas citas sin marcar"
        }
        return mostrar(
            context = context,
            id = ID_AVISO,
            titulo = "Sol García Estilista",
            texto = texto,
            ampliado = "$texto. Ábrelas para marcarlas como pagadas o canceladas.",
        )
    }

    /** Aviso de las citas de mañana que todavía no se han recordado. */
    fun mostrarRecordatorio(context: Context, cuantas: Int): Boolean {
        if (cuantas <= 0) return false
        val texto = if (cuantas == 1) {
            "Mañana tienes 1 cita por recordar"
        } else {
            "Mañana tienes $cuantas citas por recordar"
        }
        return mostrar(
            context = context,
            id = ID_RECORDATORIOS,
            titulo = "Sol Estilista",
            texto = texto,
            ampliado = "$texto. Ábrelas para enviar el recordatorio por WhatsApp.",
            abrirRecordatorios = true,
        )
    }

    /** Aviso de prueba, para comprobar que todo funciona. */
    fun mostrarPrueba(context: Context): Boolean = mostrar(
        context = context,
        id = ID_PRUEBA,
        titulo = "Sol García Estilista",
        texto = "Este es el aviso diario",
        ampliado = "Si ves este mensaje, los avisos funcionan. Cada día a la hora " +
            "que elijas te recordará marcar las citas que te queden pendientes.",
    )

    /** Retira de la barra el aviso de recordatorios, si estuviera puesto. */
    fun cancelarRecordatorio(context: Context) {
        NotificationManagerCompat.from(context).apply {
            cancel(ID_RECORDATORIOS)
            cancel(ID_PRUEBA_RECORDATORIOS)
        }
    }

    /** Aviso de prueba del recordatorio de WhatsApp. */
    fun mostrarPruebaRecordatorio(context: Context): Boolean = mostrar(
        context = context,
        id = ID_PRUEBA_RECORDATORIOS,
        titulo = "Sol Estilista",
        texto = "Este es el aviso de citas de mañana",
        ampliado = "Si ves este mensaje, el aviso de recordatorios funciona. " +
            "Al tocarlo se abre la lista de citas de mañana.",
        abrirRecordatorios = true,
    )

    /**
     * Avisa de que la copia diaria en Drive no se ha podido hacer. Solo sale
     * después de varios reintentos, para no molestar por un corte de internet
     * de un momento.
     */
    fun mostrarFalloDeCopia(context: Context, motivo: String): Boolean = mostrar(
        context = context,
        id = ID_COPIA_FALLIDA,
        titulo = "No se ha podido copiar a Drive",
        texto = motivo,
        ampliado = "$motivo Abre Ajustes para revisar la carpeta o copiar a mano.",
        canal = CANAL_COPIA,
    )

    private fun mostrar(
        context: Context,
        id: Int,
        titulo: String,
        texto: String,
        ampliado: String,
        canal: String = CANAL_AVISO,
        abrirRecordatorios: Boolean = false,
    ): Boolean {
        if (!permisoConcedido(context)) return false

        val intencion = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (abrirRecordatorios) action = ACCION_ABRIR_RECORDATORIOS
        }
        val pendiente = PendingIntent.getActivity(
            context,
            // Cada aviso tiene su propia petición para que uno no sobrescriba
            // la intención de otro.
            id,
            intencion,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notificacion = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.mipmap.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(ampliado))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendiente)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(id, notificacion)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
