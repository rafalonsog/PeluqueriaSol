package com.solgarcia.estilista.datos

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Cliente::class,
        Servicio::class,
        Cita::class,
        SerieRecurrente::class,
        IngresoRapido::class,
        Gasto::class,
        Ajuste::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Convertidores::class)
abstract class BaseDatos : RoomDatabase() {

    abstract fun clienteDao(): ClienteDao
    abstract fun servicioDao(): ServicioDao
    abstract fun citaDao(): CitaDao
    abstract fun serieDao(): SerieDao
    abstract fun ingresoRapidoDao(): IngresoRapidoDao
    abstract fun gastoDao(): GastoDao
    abstract fun ajusteDao(): AjusteDao

    companion object {
        private const val NOMBRE = "sol_garcia_estilista.db"

        /** Añade la dirección del cliente y de la cita sin perder nada de lo ya guardado. */
        private val DE_LA_1_A_LA_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clientes ADD COLUMN ubicacion TEXT")
                db.execSQL("ALTER TABLE citas ADD COLUMN ubicacion TEXT")
                db.execSQL("ALTER TABLE citas ADD COLUMN enCasa INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE series ADD COLUMN ubicacion TEXT")
                db.execSQL("ALTER TABLE series ADD COLUMN enCasa INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Añade el nombre del gasto. Los gastos que ya estaban guardados se
         * quedan como «Productos», que es como se les llamaba antes.
         */
        private val DE_LA_2_A_LA_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE gastos ADD COLUMN nombre TEXT NOT NULL DEFAULT 'Productos'",
                )
            }
        }

        fun crear(context: Context): BaseDatos =
            Room.databaseBuilder(context.applicationContext, BaseDatos::class.java, NOMBRE)
                .addMigrations(DE_LA_1_A_LA_2, DE_LA_2_A_LA_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
