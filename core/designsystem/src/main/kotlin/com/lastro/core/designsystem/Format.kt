package com.lastro.core.designsystem

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/** Formatação pt-BR. Valores monetários chegam em centavos. */
object Format {
    val locale: Locale = Locale.forLanguageTag("pt-BR")

    private val number = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    private val integer = NumberFormat.getIntegerInstance(locale)
    private val quantityFormat = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 8
    }
    private val percentFormat = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", locale)
    private val full = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", locale)
    private val weekdayDay = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale)

    /** "1.234,56" sem símbolo e sem sinal. */
    fun amount(cents: Long): String = number.format(abs(cents) / 100.0)

    fun money(cents: Long, signed: Boolean = false): String {
        val sign = when {
            cents < 0 -> "−"
            signed && cents > 0 -> "+"
            else -> ""
        }
        return "${sign}R$ ${amount(cents)}"
    }

    /** "R$ 12,3 mil" / "R$ 1,2 mi" para eixos e chips. */
    fun compact(cents: Long): String {
        val reais = abs(cents) / 100.0
        val sign = if (cents < 0) "−" else ""
        return when {
            reais >= 1_000_000 -> "${sign}R$ ${percentFormat.format(reais / 1_000_000)} mi"
            reais >= 1_000 -> "${sign}R$ ${percentFormat.format(reais / 1_000)} mil"
            else -> "${sign}R$ ${integer.format(reais)}"
        }
    }

    fun percent(fraction: Float, signed: Boolean = true): String {
        val v = fraction * 100f
        val sign = if (signed && v > 0f) "+" else if (v < 0f) "−" else ""
        return "$sign${percentFormat.format(abs(v).toDouble())}%"
    }

    fun quantity(q: Double): String = quantityFormat.format(q)

    fun shortDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dayMonth)

    fun fullDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(full)

    fun dayHeader(epochDay: Long, today: Long): String = when (epochDay) {
        today -> "Hoje"
        today - 1 -> "Ontem"
        today + 1 -> "Amanhã"
        else -> LocalDate.ofEpochDay(epochDay).format(weekdayDay).replaceFirstChar { it.uppercase(locale) }
    }

    fun month(m: YearMonth): String =
        m.month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase(locale) } +
            if (m.year != YearMonth.now().year) " ${m.year}" else ""

    fun monthShort(m: YearMonth): String =
        m.month.getDisplayName(TextStyle.SHORT, locale).trimEnd('.').lowercase(locale)

    /** Converte dígitos digitados (estilo app de banco) em centavos. */
    fun digitsToCents(digits: String): Long = digits.filter { it.isDigit() }.take(13).toLongOrNull() ?: 0L

    /** Converte "12,5" ou "12.5" em Double (quantidades). */
    fun parseDecimal(text: String): Double? {
        val t = text.trim()
        return if (t.contains(',')) t.replace(".", "").replace(',', '.').toDoubleOrNull() else t.toDoubleOrNull()
    }
}
