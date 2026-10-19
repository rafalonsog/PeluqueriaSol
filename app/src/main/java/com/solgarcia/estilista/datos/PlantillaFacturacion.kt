package com.solgarcia.estilista.datos

import com.solgarcia.estilista.modelo.EstadoCita
import com.solgarcia.estilista.modelo.MetodoPago
import com.solgarcia.estilista.util.FORMATO_MES
import com.solgarcia.estilista.util.HojaExcel
import com.solgarcia.estilista.util.MESES_CORTOS
import com.solgarcia.estilista.util.aFecha
import java.time.YearMonth

/**
 * El formato de la plantilla de facturación de Sol, que es el que ella usa a
 * mano y el que sabe leer [Importador]: una pestaña por mes (`fac septiembre 26`)
 * y, dentro, una fila por servicio cobrado con el importe en la columna de su
 * forma de pago: Bizum, Tarjeta o Efectivo.
 *
 * Está aquí, aparte del resto del libro, porque así se puede comprobar el
 * viaje completo: se exporta con esto, se lee con el lector y se vuelve a
 * importar sin perder nada.
 */
object PlantillaFacturacion {

    /** Columnas de la cabecera, iguales que en la plantilla de Sol. */
    private val CABECERA = listOf("NOMBRE", "Bizum", "Tarjeta", "Efectivo", "Total Servicio")

    /** Un nombre de pestaña como el suyo: «fac septiembre 26». */
    private fun nombreDeLaHoja(mes: YearMonth): String =
        "fac ${mes.atDay(1).format(FORMATO_MES)} ${mes.year % 100}"

    /** La esquina de la cabecera, que es donde ella apunta el mes: «sep-26». */
    private fun etiquetaDelMes(mes: YearMonth): String =
        "${MESES_CORTOS[mes.monthValue - 1]}-${mes.year % 100}"

    /**
     * Una pestaña por cada mes con servicios cobrados, de la más antigua a la
     * más reciente.
     */
    fun hojas(citas: List<Cita>, nombresCliente: Map<Long, String>): List<HojaExcel> {
        val meses = citas
            .filter { it.estado == EstadoCita.PAGADO }
            .map { YearMonth.from(it.fecha.aFecha()) }
            .distinct()
            .sorted()

        return meses.map { mes -> hoja(mes, citas, nombresCliente) }
    }

    private fun hoja(
        mes: YearMonth,
        citas: List<Cita>,
        nombresCliente: Map<Long, String>,
    ): HojaExcel {
        val filas = mutableListOf<List<Any?>>()
        filas += listOf<Any?>(etiquetaDelMes(mes)) + CABECERA

        val delMes = citas
            .filter { it.estado == EstadoCita.PAGADO && YearMonth.from(it.fecha.aFecha()) == mes }
            .sortedWith(compareBy({ it.fecha }, { it.horaMinutos }))

        var bizum = 0
        var tarjeta = 0
        var efectivo = 0

        delMes.forEach { cita ->
            val cobrado = cita.importeCobradoCentimos ?: 0
            val enBizum = cobrado.takeIf { cita.metodoPago == MetodoPago.BIZUM }
            val enTarjeta = cobrado.takeIf { cita.metodoPago == MetodoPago.TARJETA }
            val enEfectivo = cobrado.takeIf { cita.metodoPago == MetodoPago.EFECTIVO }
            bizum += enBizum ?: 0
            tarjeta += enTarjeta ?: 0
            efectivo += enEfectivo ?: 0

            filas += listOf<Any?>(
                cita.fecha.aFecha().dayOfMonth,
                cita.clienteId?.let { nombresCliente[it] } ?: "Sin clienta",
                enBizum?.let { it / 100.0 },
                enTarjeta?.let { it / 100.0 },
                enEfectivo?.let { it / 100.0 },
                cobrado / 100.0,
            )
        }

        filas += listOf<Any?>(
            "TOTAL MES",
            null,
            bizum / 100.0,
            tarjeta / 100.0,
            efectivo / 100.0,
            (bizum + tarjeta + efectivo) / 100.0,
        )

        return HojaExcel(nombreDeLaHoja(mes), filas)
    }
}
