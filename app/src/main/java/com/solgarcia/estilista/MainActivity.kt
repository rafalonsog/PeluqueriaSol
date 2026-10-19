package com.solgarcia.estilista

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.solgarcia.estilista.notificaciones.ProgramadorCopia
import com.solgarcia.estilista.ui.componentes.sonidoAlTocar
import com.solgarcia.estilista.ui.navegacion.Navegacion
import com.solgarcia.estilista.ui.theme.EstilistaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pedirPermisoAvisos =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EstilistaTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .sonidoAlTocar(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Navegacion()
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
}
