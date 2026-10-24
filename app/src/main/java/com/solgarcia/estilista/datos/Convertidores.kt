package com.solgarcia.estilista.datos

import androidx.room.TypeConverter
import com.solgarcia.estilista.modelo.CategoriaActividad
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago

/** Convierte los enumerados a texto para poder guardarlos en la base de datos. */
class Convertidores {

    @TypeConverter
    fun estadoATexto(estado: EstadoCita?): String? = estado?.name

    @TypeConverter
    fun textoAEstado(texto: String?): EstadoCita? =
        texto?.let { valor -> EstadoCita.entries.firstOrNull { it.name == valor } }

    @TypeConverter
    fun metodoATexto(metodo: MetodoPago?): String? = metodo?.name

    @TypeConverter
    fun textoAMetodo(texto: String?): MetodoPago? =
        texto?.let { valor -> MetodoPago.entries.firstOrNull { it.name == valor } }

    @TypeConverter
    fun categoriaATexto(categoria: CategoriaActividad?): String? = categoria?.name

    @TypeConverter
    fun textoACategoria(texto: String?): CategoriaActividad? =
        texto?.let { valor -> CategoriaActividad.entries.firstOrNull { it.name == valor } }
}
