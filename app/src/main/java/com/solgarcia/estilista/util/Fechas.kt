package com.solgarcia.estilista.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Idioma y zona horaria que usa toda la aplicación. */
val IDIOMA_ES: Locale = Locale.forLanguageTag("es-ES")

val FORMATO_FECHA_CORTA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
val FORMATO_DIA_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM", IDIOMA_ES)
val FORMATO_DIA_LARGO: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", IDIOMA_ES)
val FORMATO_MES_LARGO: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", IDIOMA_ES)
val FORMATO_DIA_SEMANA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", IDIOMA_ES)
val FORMATO_FECHA_HORA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'a las' HH:mm", IDIOMA_ES)

/** Nombre del mes a secas y en minúscula: «septiembre». */
val FORMATO_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", IDIOMA_ES)

fun LocalDate.aEpochDay(): Long = toEpochDay()

fun Long.aFecha(): LocalDate = LocalDate.ofEpochDay(this)

/** Fecha larga con la inicial en mayúscula: «Miércoles, 22 de octubre». */
fun fechaLarga(fecha: LocalDate): String =
    fecha.format(FORMATO_DIA_LARGO).replaceFirstChar { it.uppercase(IDIOMA_ES) }

fun fechaLarga(fecha: Long): String = fechaLarga(fecha.aFecha())

fun hoy(): LocalDate = LocalDate.now()

fun hoyEpoch(): Long = LocalDate.now().toEpochDay()

/** Convierte minutos desde medianoche a un texto del tipo "09:30". */
fun minutosAHora(minutos: Int): String =
    String.format(IDIOMA_ES, "%02d:%02d", minutos / 60, minutos % 60)

/** Convierte una hora y unos minutos a minutos desde medianoche. */
fun horaAMinutos(hora: Int, minuto: Int): Int = hora * 60 + minuto

/** Duración legible: «45 min», «1 h» o «2 h 15 min». */
fun duracionLegible(minutos: Int): String {
    val total = minutos.coerceAtLeast(0)
    val horas = total / 60
    val resto = total % 60
    return when {
        horas == 0 -> "$resto min"
        resto == 0 -> "$horas h"
        else -> "$horas h $resto min"
    }
}

/** Hora actual expresada en minutos desde medianoche. */
fun minutosAhora(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

/** Primer y último día de un mes, en epochDay. */
fun YearMonth.primerDia(): Long = atDay(1).toEpochDay()

fun YearMonth.ultimoDia(): Long = atEndOfMonth().toEpochDay()

/** Lunes y domingo de la semana a la que pertenece una fecha. */
fun lunesDe(fecha: LocalDate): LocalDate =
    fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun domingoDe(fecha: LocalDate): LocalDate = lunesDe(fecha).plusDays(6)

/** Nombres cortos de la semana, de lunes a domingo. */
val DIAS_SEMANA_CORTOS = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

val MESES_CORTOS = listOf(
    "ene", "feb", "mar", "abr", "may", "jun",
    "jul", "ago", "sep", "oct", "nov", "dic",
)

fun plural(cantidad: Int, singular: String, plural: String): String =
    if (cantidad == 1) "$cantidad $singular" else "$cantidad $plural"
