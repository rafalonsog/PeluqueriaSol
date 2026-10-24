package com.solgarcia.estilista.datos

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Versión actual del esquema. Si cambia, hay que añadir su migración. */
internal const val VERSION_BD = 6

@Database(
    entities = [
        Cliente::class,
        Servicio::class,
        Cita::class,
        CitaServicio::class,
        Actividad::class,
        SerieRecurrente::class,
        SerieServicio::class,
        IngresoRapido::class,
        Gasto::class,
        Ajuste::class,
    ],
    version = VERSION_BD,
    exportSchema = true,
)
@TypeConverters(Convertidores::class)
abstract class BaseDatos : RoomDatabase() {

    abstract fun clienteDao(): ClienteDao
    abstract fun servicioDao(): ServicioDao
    abstract fun citaDao(): CitaDao
    abstract fun citaServicioDao(): CitaServicioDao
    abstract fun actividadDao(): ActividadDao
    abstract fun serieDao(): SerieDao
    abstract fun serieServicioDao(): SerieServicioDao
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

        /**
         * Añade las actividades personales de la agenda. Van en su propia tabla
         * para no mezclarse con las citas de trabajo.
         */
        private val DE_LA_3_A_LA_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `actividades` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `titulo` TEXT NOT NULL,
                        `fecha` INTEGER NOT NULL,
                        `todoElDia` INTEGER NOT NULL,
                        `horaMinutos` INTEGER,
                        `duracionMinutos` INTEGER,
                        `categoria` TEXT NOT NULL,
                        `ubicacion` TEXT,
                        `notas` TEXT,
                        `creadoEn` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_actividades_fecha` " +
                        "ON `actividades` (`fecha`)"
                )
            }
        }

        /**
         * Añade la marca de los recordatorios de WhatsApp. Las citas que ya
         * existían se quedan sin marcar, como es debido.
         */
        private val DE_LA_4_A_LA_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE citas ADD COLUMN recordatorioEnviadoEn INTEGER")
            }
        }

        /**
         * Añade los servicios por cita. Cada cita y cada serie que ya existían
         * se quedan con una única línea copiada de sus datos actuales, así que
         * no se pierde nada y la agenda sigue funcionando igual.
         */
        private val DE_LA_5_A_LA_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cita_servicios` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `citaId` INTEGER NOT NULL,
                        `servicioId` INTEGER,
                        `nombre` TEXT NOT NULL,
                        `precioCentimos` INTEGER NOT NULL,
                        `duracionMinutos` INTEGER NOT NULL,
                        `orden` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cita_servicios_citaId` " +
                        "ON `cita_servicios` (`citaId`)"
                )
                db.execSQL(
                    """
                    INSERT INTO `cita_servicios`
                        (`citaId`, `servicioId`, `nombre`, `precioCentimos`, `duracionMinutos`, `orden`)
                    SELECT `id`, `servicioId`, `tituloServicio`, `importePrevistoCentimos`,
                        `duracionMinutos`, 0
                    FROM `citas`
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `serie_servicios` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `serieId` INTEGER NOT NULL,
                        `servicioId` INTEGER,
                        `nombre` TEXT NOT NULL,
                        `precioCentimos` INTEGER NOT NULL,
                        `duracionMinutos` INTEGER NOT NULL,
                        `orden` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_serie_servicios_serieId` " +
                        "ON `serie_servicios` (`serieId`)"
                )
                db.execSQL(
                    """
                    INSERT INTO `serie_servicios`
                        (`serieId`, `servicioId`, `nombre`, `precioCentimos`, `duracionMinutos`, `orden`)
                    SELECT `id`, `servicioId`, `tituloServicio`, `importeCentimos`,
                        `duracionMinutos`, 0
                    FROM `series`
                    """.trimIndent()
                )
            }
        }

        /**
         * Todas las migraciones que conoce la aplicación.
         *
         * Se expone para que las pruebas puedan comprobar que no falta ningún
         * salto de versión. No se debe usar `fallbackToDestructiveMigration()`:
         * si falta una migración, es preferible que Room falle y conserve los
         * datos a que borre la base de datos en silencio.
         */
        internal val MIGRACIONES: Array<Migration> = arrayOf(
            DE_LA_1_A_LA_2,
            DE_LA_2_A_LA_3,
            DE_LA_3_A_LA_4,
            DE_LA_4_A_LA_5,
            DE_LA_5_A_LA_6,
        )

        fun crear(context: Context): BaseDatos =
            Room.databaseBuilder(context.applicationContext, BaseDatos::class.java, NOMBRE)
                .addMigrations(*MIGRACIONES)
                .build()
    }
}
