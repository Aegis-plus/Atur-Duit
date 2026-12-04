package com.aegisplus.aturduit.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

val LocaleId: Locale = Locale.forLanguageTag("id-ID")

/** Rp1.250.000 — pemisah ribuan titik, tanpa spasi setelah "Rp". */
fun formatRupiah(amount: Long): String {
    val digits = groupThousands(abs(amount))
    return if (amount < 0) "-Rp$digits" else "Rp$digits"
}

fun groupThousands(value: Long): String =
    String.format(Locale.US, "%,d", value).replace(',', '.')

/** Rp2,5 jt · Rp750 rb — untuk tempat sempit seperti sumbu grafik dan tabel. */
fun formatRupiahCompact(amount: Long): String =
    (if (amount < 0) "-Rp" else "Rp") + compactNumber(abs(amount))

fun compactNumber(value: Long): String = when {
    value >= 1_000_000_000_000 -> oneDecimal(value, 1_000_000_000_000) + " T"
    value >= 1_000_000_000 -> oneDecimal(value, 1_000_000_000) + " M"
    value >= 1_000_000 -> oneDecimal(value, 1_000_000) + " jt"
    value >= 1_000 -> oneDecimal(value, 1_000) + " rb"
    else -> value.toString()
}

private fun oneDecimal(value: Long, unit: Long): String {
    val tenths = (value * 10 + unit / 2) / unit
    val whole = tenths / 10
    val fraction = tenths % 10
    return if (fraction == 0L || whole >= 100) whole.toString() else "$whole,$fraction"
}

fun formatPercent(ratio: Float): String = "${(ratio * 100).roundToInt()}%"

private val MONTH_FULL = DateTimeFormatter.ofPattern("MMMM yyyy", LocaleId)
private val MONTH_SHORT = DateTimeFormatter.ofPattern("MMM yyyy", LocaleId)
private val MONTH_NAME = DateTimeFormatter.ofPattern("MMMM", LocaleId)
private val MONTH_ABBREV = DateTimeFormatter.ofPattern("MMM", LocaleId)
private val DAY_FULL = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", LocaleId)
private val DAY_MEDIUM = DateTimeFormatter.ofPattern("d MMM yyyy", LocaleId)
private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMMM", LocaleId)

/** Desember 2026 */
fun YearMonth.fullLabel(): String = format(MONTH_FULL)

/** Des 2026 */
fun YearMonth.shortLabel(): String = format(MONTH_SHORT)

/** Desember */
fun YearMonth.nameLabel(): String = format(MONTH_NAME)

/** Des */
fun YearMonth.abbrevLabel(): String = format(MONTH_ABBREV)

/** Kamis, 3 Desember 2026 */
fun LocalDate.fullLabel(): String = format(DAY_FULL)

/** 3 Des 2026 */
fun LocalDate.mediumLabel(): String = format(DAY_MEDIUM)

/** 3 Desember */
fun LocalDate.dayMonthLabel(): String = format(DAY_MONTH)
