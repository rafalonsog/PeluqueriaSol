package com.solgarcia.estilista.datos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.solgarcia.estilista.modelo.EstadoCita
import kotlinx.coroutines.flow.Flow

@Dao
interface ClienteDao {

    @Query("SELECT * FROM clientes ORDER BY activo DESC, nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<Cliente>>

    @Query(
        "SELECT * FROM clientes WHERE nombre LIKE '%' || :texto || '%' " +
            "OR IFNULL(telefono, '') LIKE '%' || :texto || '%' ORDER BY nombre COLLATE NOCASE"
    )
    fun observarBusqueda(texto: String): Flow<List<Cliente>>

    @Query("SELECT * FROM clientes WHERE id = :id")
    fun observarPorId(id: Long): Flow<Cliente?>

    @Query("SELECT * FROM clientes WHERE id = :id")
    suspend fun porId(id: Long): Cliente?

    @Query("SELECT * FROM clientes ORDER BY nombre COLLATE NOCASE")
    suspend fun todosAhora(): List<Cliente>

    @Query("SELECT COUNT(*) FROM clientes")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(cliente: Cliente): Long

    @Update
    suspend fun actualizar(cliente: Cliente)

    @Delete
    suspend fun borrar(cliente: Cliente)
}

@Dao
interface ServicioDao {

    @Query("SELECT * FROM servicios ORDER BY activo DESC, orden, nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<Servicio>>

    @Query("SELECT * FROM servicios WHERE activo = 1 ORDER BY orden, nombre COLLATE NOCASE")
    suspend fun activosAhora(): List<Servicio>

    @Query("SELECT * FROM servicios ORDER BY orden, nombre COLLATE NOCASE")
    suspend fun todosAhora(): List<Servicio>

    @Query("SELECT COUNT(*) FROM servicios")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(servicio: Servicio): Long

    @Update
    suspend fun actualizar(servicio: Servicio)

    @Delete
    suspend fun borrar(servicio: Servicio)
}

@Dao
interface CitaDao {

    @Query("SELECT * FROM citas WHERE fecha = :fecha ORDER BY horaMinutos, id")
    fun observarDia(fecha: Long): Flow<List<Cita>>

    @Query("SELECT * FROM citas WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha, horaMinutos, id")
    fun observarRango(desde: Long, hasta: Long): Flow<List<Cita>>

    @Query("SELECT * FROM citas WHERE id = :id")
    fun observarPorId(id: Long): Flow<Cita?>

    @Query("SELECT * FROM citas WHERE id = :id")
    suspend fun porId(id: Long): Cita?

    @Query("SELECT * FROM citas WHERE clienteId = :clienteId ORDER BY fecha DESC, horaMinutos DESC")
    fun observarDeCliente(clienteId: Long): Flow<List<Cita>>

    @Query("SELECT * FROM citas WHERE estado = :estado ORDER BY fecha, horaMinutos")
    fun observarPorEstado(estado: EstadoCita): Flow<List<Cita>>

    /**
     * Citas de hoy o de días anteriores que siguen sin marcarse, es decir, las
     * que continúan en «Pendiente». Las de «Pendiente de pago» no entran.
     */
    @Query(
        "SELECT * FROM citas WHERE fecha <= :hoy AND estado = 'PENDIENTE_REALIZAR' " +
            "ORDER BY fecha, horaMinutos"
    )
    suspend fun pendientesSinMarcarHasta(hoy: Long): List<Cita>

    @Query("SELECT * FROM citas WHERE serieId = :serieId ORDER BY fecha, horaMinutos")
    suspend fun porSerie(serieId: Long): List<Cita>

    @Insert
    suspend fun insertar(cita: Cita): Long

    @Insert
    suspend fun insertarTodas(citas: List<Cita>): List<Long>

    @Update
    suspend fun actualizar(cita: Cita)

    @Delete
    suspend fun borrar(cita: Cita)

    @Query("DELETE FROM citas WHERE serieId = :serieId")
    suspend fun borrarTodaLaSerie(serieId: Long)

    @Query(
        "DELETE FROM citas WHERE serieId = :serieId " +
            "AND (fecha > :fecha OR (fecha = :fecha AND horaMinutos >= :hora))"
    )
    suspend fun borrarSerieDesde(serieId: Long, fecha: Long, hora: Int)

    @Query("SELECT * FROM citas WHERE serieId = :serieId")
    suspend fun todasDeSerie(serieId: Long): List<Cita>

    @Query("UPDATE citas SET clienteId = NULL WHERE clienteId = :clienteId")
    suspend fun desvincularCliente(clienteId: Long)

    @Query("SELECT * FROM citas ORDER BY fecha, horaMinutos")
    suspend fun todasAhora(): List<Cita>
}

@Dao
interface SerieDao {

    @Query("SELECT * FROM series ORDER BY id DESC")
    fun observarTodas(): Flow<List<SerieRecurrente>>

    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun porId(id: Long): SerieRecurrente?

    @Insert
    suspend fun insertar(serie: SerieRecurrente): Long

    @Update
    suspend fun actualizar(serie: SerieRecurrente)

    @Query("UPDATE series SET activa = 0 WHERE id = :id")
    suspend fun desactivar(id: Long)
}

@Dao
interface IngresoRapidoDao {

    @Query("SELECT * FROM ingresos_rapidos WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha DESC, id DESC")
    fun observarRango(desde: Long, hasta: Long): Flow<List<IngresoRapido>>

    @Query("SELECT * FROM ingresos_rapidos WHERE id = :id")
    suspend fun porId(id: Long): IngresoRapido?

    @Insert
    suspend fun insertar(ingreso: IngresoRapido): Long

    @Update
    suspend fun actualizar(ingreso: IngresoRapido)

    @Delete
    suspend fun borrar(ingreso: IngresoRapido)

    @Query("SELECT * FROM ingresos_rapidos ORDER BY fecha, id")
    suspend fun todosAhora(): List<IngresoRapido>
}

@Dao
interface GastoDao {

    @Query("SELECT * FROM gastos WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha DESC, id DESC")
    fun observarRango(desde: Long, hasta: Long): Flow<List<Gasto>>

    @Query("SELECT * FROM gastos WHERE id = :id")
    suspend fun porId(id: Long): Gasto?

    @Insert
    suspend fun insertar(gasto: Gasto): Long

    @Update
    suspend fun actualizar(gasto: Gasto)

    @Delete
    suspend fun borrar(gasto: Gasto)

    @Query("SELECT * FROM gastos ORDER BY fecha, id")
    suspend fun todosAhora(): List<Gasto>
}

@Dao
interface AjusteDao {

    @Query("SELECT * FROM ajustes WHERE clave = :clave")
    fun observar(clave: String): Flow<Ajuste?>

    @Query("SELECT * FROM ajustes WHERE clave = :clave")
    suspend fun porClave(clave: String): Ajuste?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(ajuste: Ajuste)
}
