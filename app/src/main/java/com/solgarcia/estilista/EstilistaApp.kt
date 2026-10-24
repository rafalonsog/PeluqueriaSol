package com.solgarcia.estilista

import android.app.Application
import android.content.Context
import android.util.Log
import com.solgarcia.estilista.datos.BaseDatos
import com.solgarcia.estilista.datos.CopiaDrive
import com.solgarcia.estilista.datos.Repositorio
import com.solgarcia.estilista.notificaciones.Notificaciones
import com.solgarcia.estilista.notificaciones.ProgramadorAviso
import com.solgarcia.estilista.notificaciones.ProgramadorCopia
import com.solgarcia.estilista.notificaciones.ProgramadorRecordatorios
import com.solgarcia.estilista.util.RegistroFallos
import com.solgarcia.estilista.util.RegistroVida
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Punto único donde se crean la base de datos y el repositorio. */
class Contenedor(context: Context) {
    val baseDatos: BaseDatos = BaseDatos.crear(context)
    val repositorio: Repositorio = Repositorio(baseDatos)
}

class EstilistaApp : Application() {

    lateinit var contenedor: Contenedor
        private set

    /**
     * Alcance para trabajos en segundo plano. Lo usan, entre otros, los
     * receptores del aviso diario: cuando salta la alarma, la app puede estar
     * cerrada, y hay que poder consultar los datos y avisar igualmente.
     */
    val alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Se engancha antes que nada, para enterarnos de cualquier fallo.
        RegistroFallos.instalar(this)
        RegistroVida.instalar(this)

        contenedor = Contenedor(this)

        Notificaciones.crearCanal(this)

        alcance.launch {
            try {
                val repositorio = contenedor.repositorio
                repositorio.sembrarCatalogoSiEsNecesario()
                repositorio.retirarServicioTratamientoCapilar()
                ProgramadorAviso.programar(this@EstilistaApp, repositorio.horaDelAviso())
                ProgramadorRecordatorios.programar(
                    this@EstilistaApp,
                    repositorio.horaDeRecordatorios(),
                )
                // La copia de Drive solo se programa si está activada. Antes de
                // programarla se intenta recuperar el permiso de la carpeta:
                // Android lo conserva al actualizar la app, pero si la lista de
                // permisos aparece vacía, volver a pedirlo con la misma URI no
                // molesta a la usuaria y evita tener que enlazarla de nuevo.
                if (repositorio.copiaActiva()) {
                    CopiaDrive.asegurarPermiso(this@EstilistaApp, repositorio.carpetaDeCopia())
                    ProgramadorCopia.programar(this@EstilistaApp)
                } else {
                    ProgramadorCopia.cancelar(this@EstilistaApp)
                }
            } catch (e: Exception) {
                // Un problema al preparar los datos no debe tirar la aplicación.
                Log.e("EstilistaApp", "No se pudieron preparar los datos iniciales", e)
            }
        }
    }
}
