package com.solgarcia.estilista.datos

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.util.Excel
import com.solgarcia.estilista.util.FORMATO_FECHA_CORTA
import com.solgarcia.estilista.util.HojaExcel
import com.solgarcia.estilista.util.MESES_CORTOS
import com.solgarcia.estilista.util.aFecha
import com.solgarcia.estilista.util.minutosAHora
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/**
 * Prepara el libro de Excel con todos los datos y lo deja listo para
 * compartirlo (por ejemplo, subirlo a Google Drive o guardarlo en el móvil).
 *
 * El libro lleva dos partes: delante, las pestañas de la plantilla de
 * facturación (una por mes, en el formato de siempre), que son las que se
 * pueden volver a importar; y detrás, las pestañas de detalle de la aplicación.
 */
object Exportador {

    /** Construye las pestañas del libro a partir de los datos guardados. */
    suspend fun construirHojas(repositorio: Repositorio): List<HojaExcel> {
        val clientes = repositorio.clientesAhora()
        val servicios = repositorio.serviciosTodosAhora()
        val citas = repositorio.citasTodasAhora()
        val serviciosDeCitas = repositorio.serviciosDeCitasTodosAhora()
        val actividades = repositorio.actividadesTodasAhora()
        val rapidos = repositorio.ingresosRapidosTodosAhora()
        val gastos = repositorio.gastosTodosAhora()
        val nombresCliente = clientes.associate { it.id to it.nombre }

        return PlantillaFacturacion.hojas(citas, nombresCliente) + listOf(
            hojaCitas(citas, nombresCliente),
            hojaServiciosDeCitas(citas, serviciosDeCitas, nombresCliente),
            hojaActividades(actividades),
            hojaIngresos(citas, nombresCliente),
            hojaIngresosRapidos(rapidos),
            hojaGastos(gastos),
            hojaClientes(clientes, citas),
            hojaServicios(servicios),
            hojaResumen(citas, rapidos, gastos),
        )
    }

    private fun hojaCitas(
        citas: List<Cita>,
        nombresCliente: Map<Long, String>,
    ): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>(
            "Fecha", "Hora", "Cliente", "Servicio", "Duración (min)", "Estado", "Lugar",
            "Importe previsto (€)", "Importe cobrado (€)", "Método de pago", "Notas",
        )
        citas.forEach { cita ->
            filas += listOf<Any?>(
                cita.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                minutosAHora(cita.horaMinutos),
                cita.clienteId?.let { nombresCliente[it] } ?: "Sin cliente",
                cita.tituloServicio,
                cita.duracionMinutos,
                cita.estado.etiqueta,
                lugarDe(cita),
                cita.importePrevistoCentimos / 100.0,
                cita.importeCobradoCentimos?.let { it / 100.0 },
                cita.metodoPago?.etiqueta,
                cita.notas,
            )
        }
        return HojaExcel("Citas", filas)
    }

    /** Detalle de cada servicio de cada cita, para analizar por servicio. */
    private fun hojaServiciosDeCitas(
        citas: List<Cita>,
        lineas: List<CitaServicio>,
        nombresCliente: Map<Long, String>,
    ): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>(
            "Fecha", "Hora", "Cliente", "Servicio", "Duración (min)", "Precio (€)",
            "Nº", "Estado de la cita",
        )
        val porCita = lineas.groupBy { it.citaId }
        citas.sortedWith(compareBy({ it.fecha }, { it.horaMinutos })).forEach { cita ->
            val deCita = porCita[cita.id].orEmpty()
            if (deCita.isEmpty()) {
                filas += listOf<Any?>(
                    cita.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                    minutosAHora(cita.horaMinutos),
                    cita.clienteId?.let { nombresCliente[it] } ?: "Sin cliente",
                    cita.tituloServicio,
                    cita.duracionMinutos,
                    cita.importePrevistoCentimos / 100.0,
                    1,
                    cita.estado.etiqueta,
                )
            } else {
                deCita.forEachIndexed { indice, linea ->
                    filas += listOf<Any?>(
                        cita.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                        minutosAHora(cita.horaMinutos),
                        cita.clienteId?.let { nombresCliente[it] } ?: "Sin cliente",
                        linea.nombre,
                        linea.duracionMinutos,
                        linea.precioCentimos / 100.0,
                        indice + 1,
                        cita.estado.etiqueta,
                    )
                }
            }
        }
        return HojaExcel("Servicios de citas", filas)
    }

    private fun hojaActividades(actividades: List<Actividad>): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>(
            "Fecha", "Hora", "Duración (min)", "Todo el día", "Título", "Categoría",
            "Lugar", "Notas",
        )
        actividades.forEach { actividad ->
            filas += listOf<Any?>(
                actividad.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                if (actividad.todoElDia) "" else actividad.horaMinutos?.let { minutosAHora(it) },
                if (actividad.todoElDia) null else actividad.duracionMinutos,
                if (actividad.todoElDia) "Sí" else "No",
                actividad.titulo,
                actividad.categoria.etiqueta,
                actividad.ubicacion,
                actividad.notas,
            )
        }
        return HojaExcel("Actividades", filas)
    }

    private fun hojaIngresos(
        citas: List<Cita>,
        nombresCliente: Map<Long, String>,
    ): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>("Fecha", "Cliente", "Servicio", "Importe (€)", "Método de pago")
        citas.filter { it.estado == EstadoCita.PAGADO }.forEach { cita ->
            filas += listOf<Any?>(
                cita.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                cita.clienteId?.let { nombresCliente[it] } ?: "Sin cliente",
                cita.tituloServicio,
                (cita.importeCobradoCentimos ?: 0) / 100.0,
                cita.metodoPago?.etiqueta,
            )
        }
        return HojaExcel("Ingresos", filas)
    }

    private fun hojaIngresosRapidos(rapidos: List<IngresoRapido>): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>("Fecha", "Concepto", "Importe (€)", "Método de pago")
        rapidos.forEach { ingreso ->
            filas += listOf<Any?>(
                ingreso.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                ingreso.concepto,
                ingreso.importeCentimos / 100.0,
                ingreso.metodoPago.etiqueta,
            )
        }
        return HojaExcel("Ingresos rápidos", filas)
    }

    private fun hojaGastos(gastos: List<Gasto>): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>("Fecha", "Nombre", "Importe (€)", "Nota")
        gastos.forEach { gasto ->
            filas += listOf<Any?>(
                gasto.fecha.aFecha().format(FORMATO_FECHA_CORTA),
                gasto.nombre,
                gasto.importeCentimos / 100.0,
                gasto.nota,
            )
        }
        return HojaExcel("Gastos", filas)
    }

    private fun hojaClientes(clientes: List<Cliente>, citas: List<Cita>): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>(
            "Nombre", "Teléfono", "Dirección", "Notas", "Citas", "Total cobrado (€)", "Pendiente (€)",
        )
        clientes.forEach { cliente ->
            val suyas = citas.filter { it.clienteId == cliente.id }
            filas += listOf<Any?>(
                cliente.nombre,
                cliente.telefono,
                cliente.ubicacion,
                cliente.notas,
                suyas.count { it.estado != EstadoCita.CANCELADO },
                suyas.filter { it.estado == EstadoCita.PAGADO }
                    .sumOf { it.importeCobradoCentimos ?: 0 } / 100.0,
                suyas.filter { it.estado == EstadoCita.PENDIENTE_PAGO }
                    .sumOf { it.importePrevistoCentimos } / 100.0,
            )
        }
        return HojaExcel("Clientes", filas)
    }

    private fun hojaServicios(servicios: List<Servicio>): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>("Servicio", "Precio (€)", "Duración (min)", "Activo")
        servicios.forEach { servicio ->
            filas += listOf<Any?>(
                servicio.nombre,
                servicio.precioCentimos / 100.0,
                servicio.duracionMinutos,
                if (servicio.activo) "Sí" else "No",
            )
        }
        return HojaExcel("Servicios", filas)
    }

    private fun hojaResumen(
        citas: List<Cita>,
        rapidos: List<IngresoRapido>,
        gastos: List<Gasto>,
    ): HojaExcel {
        val meses = (citas.map { it.fecha } + rapidos.map { it.fecha } + gastos.map { it.fecha })
            .map { YearMonth.from(it.aFecha()) }
            .distinct()
            .sorted()

        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>("Año", "Mes", "Ingresos (€)", "Gastos (€)", "Beneficio (€)")

        meses.forEach { mes ->
            val ingresosCitas = citas
                .filter { it.estado == EstadoCita.PAGADO && YearMonth.from(it.fecha.aFecha()) == mes }
                .sumOf { it.importeCobradoCentimos ?: 0 }
            val ingresosRapidos = rapidos
                .filter { YearMonth.from(it.fecha.aFecha()) == mes }
                .sumOf { it.importeCentimos }
            val totalGastos = gastos
                .filter { YearMonth.from(it.fecha.aFecha()) == mes }
                .sumOf { it.importeCentimos }

            val ingresos = ingresosCitas + ingresosRapidos
            filas += listOf<Any?>(
                mes.year,
                MESES_CORTOS[mes.monthValue - 1],
                ingresos / 100.0,
                totalGastos / 100.0,
                (ingresos - totalGastos) / 100.0,
            )
        }
        return HojaExcel("Resumen", filas)
    }

    /** Sitio donde se celebra la cita, tal y como se enseña en la aplicación. */
    private fun lugarDe(cita: Cita): String = when {
        cita.enCasa -> "En mi casa"
        !cita.ubicacion.isNullOrBlank() -> cita.ubicacion
        else -> ""
    }

    /** Escribe el libro en la carpeta de archivos temporales de la app. */
    fun escribir(context: Context, hojas: List<HojaExcel>): File {
        val carpeta = File(context.cacheDir, "exportaciones").apply { mkdirs() }
        val archivo = File(carpeta, "SolGarciaEstilista_${LocalDate.now()}.xlsx")
        Excel.escribir(archivo, hojas)
        return archivo
    }

    /** Abre el menú del sistema para guardar el archivo o enviarlo a Drive. */
    fun compartir(context: Context, archivo: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.archivos",
            archivo,
        )
        val intencion = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Datos de Sol García Estilista")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intencion, "Guardar o enviar el Excel")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
