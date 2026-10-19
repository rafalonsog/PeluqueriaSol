package com.solgarcia.estilista.datos

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago

/**
 * Todas las fechas se guardan como "día desde la época" (epochDay), que hace
 * muy sencillas las búsquedas por día, semana, mes y año.
 * Las horas se guardan como minutos transcurridos desde medianoche.
 * Los importes, siempre en céntimos, para no arrastrar errores de redondeo.
 */

@Entity(tableName = "clientes")
data class Cliente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val telefono: String? = null,
    /** Dirección del cliente: calle, portal, piso… */
    val ubicacion: String? = null,
    val notas: String? = null,
    val activo: Boolean = true,
    val creadoEn: Long = System.currentTimeMillis(),
)

@Entity(tableName = "servicios")
data class Servicio(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val precioCentimos: Int = 0,
    val duracionMinutos: Int = 60,
    val activo: Boolean = true,
    val orden: Int = 0,
)

@Entity(
    tableName = "citas",
    indices = [Index("fecha"), Index("clienteId"), Index("serieId")],
)
data class Cita(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clienteId: Long? = null,
    val servicioId: Long? = null,
    /** Copia del nombre del servicio, para que el histórico no cambie si se edita el catálogo. */
    val tituloServicio: String,
    val fecha: Long,
    val horaMinutos: Int,
    val duracionMinutos: Int,
    val estado: EstadoCita = EstadoCita.PENDIENTE_REALIZAR,
    val importePrevistoCentimos: Int = 0,
    val importeCobradoCentimos: Int? = null,
    val metodoPago: MetodoPago? = null,
    /** Dirección de esta cita. Al elegir cliente se copia la suya, y luego se puede cambiar. */
    val ubicacion: String? = null,
    /** Si está activo, la cita se hace en casa de la peluquera y no en la del cliente. */
    val enCasa: Boolean = false,
    val serieId: Long? = null,
    /** Posición dentro de la serie, para saber qué ocurrencias van antes o después. */
    val posicionSerie: Int = 0,
    val notas: String? = null,
    val creadoEn: Long = System.currentTimeMillis(),
)

@Entity(tableName = "series")
data class SerieRecurrente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clienteId: Long? = null,
    val servicioId: Long? = null,
    val tituloServicio: String,
    val intervaloDias: Int,
    val duracionMinutos: Int,
    val horaMinutos: Int,
    val importeCentimos: Int,
    val ubicacion: String? = null,
    val enCasa: Boolean = false,
    val notas: String? = null,
    val activa: Boolean = true,
    val creadaEn: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ingresos_rapidos", indices = [Index("fecha")])
data class IngresoRapido(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val concepto: String,
    val importeCentimos: Int,
    val metodoPago: MetodoPago,
    val creadoEn: Long = System.currentTimeMillis(),
)

@Entity(tableName = "gastos", indices = [Index("fecha")])
data class Gasto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val importeCentimos: Int,
    /** Nombre del gasto: qué producto se ha comprado. */
    val nombre: String = "Productos",
    val nota: String? = null,
    val creadoEn: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ajustes")
data class Ajuste(
    @PrimaryKey val clave: String,
    val valor: String,
)
