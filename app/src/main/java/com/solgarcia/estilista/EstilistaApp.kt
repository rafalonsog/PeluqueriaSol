package com.solgarcia.estilista

import android.app.Application
import android.content.Context
import android.util.Log
import com.solgarcia.estilista.datos.BaseDatos
import com.solgarcia.estilista.datos.Repositorio
import com.solgarcia.estilista.notificaciones.Notificaciones
import com.solgarcia.estilista.notificaciones.ProgramadorAviso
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

    override fun onCreate() {
        super.onCreate()

        // Se engancha antes que nada, para enterarnos de cualquier fallo.
        RegistroFallos.instalar(this)
        RegistroVida.instalar(this)

        contenedor = Contenedor(this)

        Notificaciones.crearCanal(this)

        val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        alcance.launch {
            try {
                val repositorio = contenedor.repositorio
                repositorio.sembrarCatalogoSiEsNecesario()
                repositorio.retirarServicioTratamientoCapilar()
                ProgramadorAviso.programar(this@EstilistaApp, repositorio.horaDelAviso())
            } catch (e: Exception) {
                // Un problema al preparar los datos no debe tirar la aplicación.
                Log.e("EstilistaApp", "No se pudieron preparar los datos iniciales", e)
            }
        }
    }
}
