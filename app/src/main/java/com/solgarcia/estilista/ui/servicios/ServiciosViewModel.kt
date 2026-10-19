package com.solgarcia.estilista.ui.servicios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solgarcia.estilista.EstilistaApp
import com.solgarcia.estilista.datos.Servicio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class ServiciosViewModel(app: Application) : AndroidViewModel(app) {

    private val repositorio = (app as EstilistaApp).contenedor.repositorio

    val servicios = repositorio.observarServicios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun guardar(servicio: Servicio) = repositorio.guardarServicio(servicio)

    suspend fun borrar(servicio: Servicio) = repositorio.borrarServicio(servicio)
}
