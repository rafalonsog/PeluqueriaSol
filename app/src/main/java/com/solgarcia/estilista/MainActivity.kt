package com.solgarcia.estilista

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.solgarcia.estilista.notificaciones.Notificaciones
import com.solgarcia.estilista.notificaciones.ProgramadorCopia
import com.solgarcia.estilista.ui.componentes.sonidoAlTocar
import com.solgarcia.estilista.ui.navegacion.Navegacion
import com.solgarcia.estilista.ui.recordatorios.RecordatoriosViewModel
import com.solgarcia.estilista.ui.theme.EstilistaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /**
     * Lo comparten la actividad (para abrirlo desde el aviso) y la navegación
     * (para el icono de la agenda). Así solo hay un camino para abrir la hoja.
     */
    private val recordatorios: RecordatoriosViewModel by viewModels()

    private val pedirPermisoAvisos =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Al girar el móvil no se vuelve a procesar la acción del aviso.
        if (savedInstanceState == null) {
            manejarIntencion(intent)
        } else if (intent?.action == Notificaciones.ACCION_ABRIR_RECORDATORIOS) {
            intent.action = null
        }

        setContent {
            EstilistaTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .sonidoAlTocar(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Navegacion(recordatorios = recordatorios)
                }
            }
        }

        // A partir de Android 13 hay que pedir permiso para poder mostrar avisos.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirPermisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Si la copia de medianoche no llegó a hacerse (móvil apagado, sin
        // internet…), se aprovecha que se abre la app para pedirla.
        (application as? EstilistaApp)?.alcance?.launch {
            try {
                ProgramadorCopia.comprobarYPedir(applicationContext)
            } catch (e: Exception) {
                Log.w("MainActivity", "No se pudo pedir la copia de Drive", e)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        manejarIntencion(intent)
    }

    /**
     * El aviso de recordatorios trae una acción que abre la hoja. Se limpia
     * después de atenderla para que no se repita al recrear la actividad.
     */
    private fun manejarIntencion(intencion: Intent?) {
        if (intencion?.action == Notificaciones.ACCION_ABRIR_RECORDATORIOS) {
            recordatorios.abrir()
            intencion.action = null
        }
    }
}
