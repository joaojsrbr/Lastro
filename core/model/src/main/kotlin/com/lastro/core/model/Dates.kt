package com.lastro.core.model

import java.time.LocalDate
import java.time.YearMonth

fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

fun Long.toLocalDate(): LocalDate = LocalDate.ofEpochDay(this)

fun Long.toYearMonth(): YearMonth = YearMonth.from(LocalDate.ofEpochDay(this))

fun YearMonth.firstEpochDay(): Long = atDay(1).toEpochDay()

fun YearMonth.lastEpochDay(): Long = atEndOfMonth().toEpochDay()

/** Próxima ocorrência de uma recorrência. */
fun Frequency.advance(epochDay: Long): Long {
    val d = LocalDate.ofEpochDay(epochDay)
    return when (this) {
        Frequency.WEEKLY -> d.plusWeeks(1)
        Frequency.MONTHLY -> d.plusMonths(1)
        Frequency.YEARLY -> d.plusYears(1)
    }.toEpochDay()
}
