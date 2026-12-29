package com.sevacare.app.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Money is whole paise, times are milliseconds, days are Indian calendar days, exactly as on the server. */
private val INDIA: ZoneId = ZoneId.of("Asia/Kolkata")
private val EN = Locale.ENGLISH
private fun at(ms: Long): ZonedDateTime = Instant.ofEpochMilli(ms).atZone(INDIA)
private fun form(p: String) = DateTimeFormatter.ofPattern(p, EN)
private val CLOCK = form("h:mm a"); private val DAY = form("d MMM"); private val LABEL = form("EEE, d MMM"); private val MONTH = form("MMMM yyyy"); private val FULL = form("d MMM yyyy"); private val SHORT_MONTH = form("MMM yyyy")

/** Digits grouped the Indian way: 12,34,567. */
fun grouped(n: Long): String { val x = n.toString(); if (x.length <= 3) return x; val head = x.dropLast(3); return head.reversed().chunked(2).joinToString(",").reversed() + "," + x.takeLast(3) }
fun rupees(paise: Long): String { val p = abs(paise); val rest = p % 100; return (if (paise < 0) "−" else "") + "₹" + grouped(p / 100) + if (rest > 0) "." + rest.toString().padStart(2, '0') else "" }
/** Large amounts the way people here say them: lakhs and crores. */
fun short(paise: Long): String {
    if (paise < 0) return "−" + short(-paise)
    val r = (paise / 100.0).roundToLong(); val one = DecimalFormat("0.0", DecimalFormatSymbols(EN))
    return when { r >= 10_000_000 -> "₹${one.format(r / 1e7)} Cr"; r >= 100_000 -> "₹${one.format(r / 1e5)} L"; r >= 10_000 -> "₹${(r / 1e3).roundToLong()}k"; r >= 1000 -> "₹${one.format(r / 1e3)}k"; else -> "₹$r" }
}
/** What someone typed as rupees, in paise. Null when it was not an amount. */
fun toPaise(x: String): Long? = x.replace(",", "").toBigDecimalOrNull()?.movePointRight(2)?.setScale(0, java.math.RoundingMode.HALF_UP)?.toLong()
/** Paise as someone would type it. */
fun typed(paise: Long?): String = paise?.let { java.math.BigDecimal(it).movePointLeft(2).stripTrailingZeros().toPlainString() } ?: ""

fun clockTime(ms: Long): String = at(ms).format(CLOCK).lowercase(EN)
fun dayName(ms: Long): String = at(ms).format(DAY)
fun dayTime(ms: Long): String = "${dayName(ms)}, ${clockTime(ms)}"
fun isoDay(ms: Long): String = at(ms).toLocalDate().toString()
fun dateLabel(day: String): String = runCatching { LocalDate.parse(day).format(LABEL) }.getOrDefault(day)
/** A day with its year, for things that happened long ago. */
fun fullDate(day: String): String = runCatching { LocalDate.parse(day).format(FULL) }.getOrDefault(day)
/** The time alone for today, with the date for any other day. */
fun whenShort(ms: Long, now: Long = System.currentTimeMillis()): String = if (isoDay(ms) == isoDay(now)) clockTime(ms) else dayTime(ms)
fun age(dob: String?): Int? = dob?.let { runCatching { Period.between(LocalDate.parse(it), LocalDate.now(INDIA)).years.coerceAtLeast(0) }.getOrNull() }
fun dayPlus(day: String, n: Long): String = LocalDate.parse(day).plusDays(n).toString()
fun monday(day: String): String = LocalDate.parse(day).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
fun monthPlus(month: String, n: Long): String = YearMonth.parse(month).plusMonths(n).toString()
fun monthName(month: String): String = YearMonth.parse(month).format(MONTH)
fun monthShort(day: String): String = LocalDate.parse(day).format(SHORT_MONTH)

fun plural(n: Number, one: String, many: String = one + "s") = "$n ${if (n.toLong() == 1L) one else many}"
fun join(vararg x: Any?) = x.filter { it != null && it != "" && it != false }.joinToString(", ")
fun lower(x: String) = x.replaceFirstChar { it.lowercase(EN) }
fun upper(x: String) = x.replaceFirstChar { it.uppercase(EN) }
fun matches(q: String, vararg parts: String?): Boolean { val all = parts.filterNotNull().joinToString(" ").lowercase(); return q.trim().lowercase().split(Regex("\\s+")).all { it in all } }
fun readingsLine(i: Row) = join(i["sys"]?.let { "BP $it/${i["dia"] ?: "–"}" }, i["pulse"]?.let { "pulse $it" }, i["spo2"]?.let { "oxygen $it%" }, i["temp"]?.let { "$it °C" }, i["pain"]?.let { "pain $it/10" })
val WEEK = listOf("1" to "Mon", "2" to "Tue", "3" to "Wed", "4" to "Thu", "5" to "Fri", "6" to "Sat", "0" to "Sun")
fun hoursLine(h: Row): String { val d = h.texts("days"); return if (d.isEmpty()) "Every day" else "${if (d.size == 7) "Every day" else WEEK.filter { it.first in d }.joinToString(", ") { it.second }}, ${h.s("from")} to ${h.s("to")}" }
