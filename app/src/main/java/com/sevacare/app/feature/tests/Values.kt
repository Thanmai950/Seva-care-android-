package com.sevacare.app.feature.tests

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.shared.WORDS
import com.sevacare.app.ui.*
import kotlinx.serialization.json.*

/** The same rules as the server's src/core/tests.ts, so high and low are marked while the lab is typing. The server decides again when it is sent. */
fun rangeFor(m: Row, sex: String?): Pair<Double?, Double?> {
    val low = m.dec("low"); val high = m.dec("high"); val f = (m.json["female"] as? JsonArray)?.map { (it as? JsonPrimitive)?.doubleOrNull } ?: return low to high
    return when (sex) { "male" -> low to high; "female" -> f[0] to f[1]; else -> (if (low == null || f[0] == null) null else minOf(low, f[0]!!)) to (if (high == null || f[1] == null) null else maxOf(high, f[1]!!)) }
}
fun numberIn(s: String): Double? = s.replace(",", "").trim().takeIf { Regex("[<>]?\\s*-?\\d+(\\.\\d+)?").matches(it) }?.replace(Regex("[<>\\s]"), "")?.toDoubleOrNull()
/** '' is usual. L and H are low and high, LL and HH dangerous, A is a word that is not the usual one. */
fun judge(m: Row, value: String, sex: String?): String {
    val (low, high) = rangeFor(m, sex); val n = numberIn(value); val cl = m.dec("critLow"); val ch = m.dec("critHigh"); val usual = m["usual"]
    return when { value.isBlank() -> ""; usual != null -> if (value.trim().equals(usual, true)) "" else "A"; n == null -> ""; cl != null && n <= cl -> "LL"; ch != null && n >= ch -> "HH"; low != null && n < low -> "L"; high != null && n > high -> "H"; else -> "" }
}
private fun plain(x: Double) = if (x == Math.floor(x) && kotlin.math.abs(x) < 1e12) grouped(x.toLong()) else x.toString()
fun rangeText(low: Double?, high: Double?, usual: String?) = usual ?: when { low != null && high != null -> "${plain(low)} to ${plain(high)}"; high != null -> "below ${plain(high)}"; low != null -> "above ${plain(low)}"; else -> "" }
private fun shown(value: String) = value.replace(",", "").toLongOrNull()?.takeIf { it >= 0 }?.let(::grouped) ?: value

/** Where a value sits, from 0 to 1. The usual range always has the same width, so every bar reads the same way. */
fun spot(v: Row): Triple<Float, Float, Float>? {
    val n = v.dec("num") ?: return null; val low = v.dec("low"); val high = v.dec("high"); val cl = v.dec("critLow"); val ch = v.dec("critHigh")
    fun part(x: Double, whole: Double) = (if (whole > 0) x / whole else 1.0).coerceIn(0.0, 1.0).toFloat()
    return if (low != null && high != null) { val wide = high - low; Triple(.28f, .72f, if (n < low) .23f - .2f * part(low - n, cl?.let { low - it } ?: wide) else if (n > high) .77f + .2f * part(n - high, ch?.let { it - high } ?: wide) else .28f + .44f * part(n - low, wide)) }
    else if (high != null) Triple(0f, .65f, if (n > high) .7f + .27f * part(n - high, ch?.let { it - high } ?: high) else maxOf(.02f, .65f * part(n, high)))
    else if (low != null) Triple(.35f, 1f, if (n < low) .3f * part(n, low) else .35f + .62f * part(n - low, low)) else null
}
private val USUAL = Color(0xFFA9CBC6); private val BAND = Color(0xFFDCEBE8)
@Composable
private fun RangeBar(v: Row) { val (from, to, at) = spot(v) ?: return; val out = v["flag"] != null
    Canvas(Modifier.fillMaxWidth().height(20.dp).padding(horizontal = 9.dp).clearAndSetSemantics {}) { val h = 10.dp.toPx(); val y = (size.height - h) / 2; val r = CornerRadius(h / 2)
        drawRoundRect(C.hair, Offset(0f, y), Size(size.width, h), r); drawRoundRect(USUAL, Offset(size.width * from, y), Size(size.width * (to - from), h), r)
        val c = Offset(size.width * at, size.height / 2); drawCircle(if (out) C.warn else C.brand, 10.dp.toPx(), c); drawCircle(Color.White, 9.dp.toPx(), c); drawCircle(if (out) C.coral else C.brand, 6.dp.toPx(), c) }
}
/** The same value over the last visits, with the usual range as a band behind it. */
@Composable
private fun Trend(v: Row) { val app = LocalApp.current; val past = v.rows("past"); val now = v.dec("num"); if (past.isEmpty() || now == null) return
    val all = past.mapNotNull { it.dec("num") } + now; val low = v.dec("low"); val high = v.dec("high"); val ends = all + listOfNotNull(low, high); val gap = ((ends.max() - ends.min()).takeIf { it > 0 } ?: 1.0) * .12; val a = ends.min() - gap; val b = ends.max() + gap
    Canvas(Modifier.fillMaxWidth().height(64.dp).padding(8.dp).clearAndSetSemantics {}) {
        fun y(n: Double) = (size.height * (1 - (n - a) / (b - a))).toFloat()
        val top = high?.let(::y) ?: 0f; val end = low?.let(::y) ?: size.height
        if (low != null || high != null) drawRoundRect(BAND, Offset(-8.dp.toPx(), top), Size(size.width + 16.dp.toPx(), end - top), CornerRadius(6.dp.toPx()))
        val dots = all.mapIndexed { i, n -> Offset(size.width * i / (all.size - 1).coerceAtLeast(1), y(n)) }; drawPath(Path().apply { dots.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }, C.brand, style = Stroke(2.dp.toPx()))
        dots.forEachIndexed { i, p -> drawCircle(C.brand, 5.dp.toPx(), p); if (i < dots.size - 1) drawCircle(Color.White, 3.dp.toPx(), p) } }
    Small("${app.t("earlier")}: " + past.joinToString(", ") { "${fullDate(isoDay(it.n("at")))} ${plain(it.dec("num") ?: 0.0)}" })
}
fun flagTone(f: String?) = when (f) { "LL", "HH" -> Tone.Bad; null, "" -> Tone.Good; else -> Tone.Warn }
/** Every value of a blood or urine report: the number, whether it is usual, and what it stands for. What needs a look comes first. */
@Composable
fun Values(vals: List<Row>) { val app = LocalApp.current
    val list = vals.sortedByDescending { when (it["flag"]) { "HH", "LL" -> 2; null -> 0; else -> 1 } }
    @Composable fun one(v: Row, m: Modifier = Modifier) { val flag = v["flag"]; val r = rangeText(v.dec("low"), v.dec("high"), v["usual"]).let { if (app.lang == "en") it else it.replace(" to ", " – ").replace("below ", "< ").replace("above ", "> ") }
        Panel(if (flag != null) C.warnSoft else Color.Unspecified, modifier = m) {
            Across(top = true) { Grow { T(v.s("name"), w = 6); if (r.isNotEmpty()) Small(app.t("usualRange", "x" to r)) }; Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) { T(shown(v.s("value")), size = S.title, w = 6); v["unit"]?.let { Small(it, Modifier.padding(bottom = 3.dp), C.ink, 5) } } }
            RangeBar(v); Tag(app.t(if (flag != null) "f_$flag" else "f_ok"), flagTone(flag), if (flag != null) "alert" else "check")
            if ("m_${v["key"]}" in WORDS) Small(app.t("m_${v["key"]}"), color = C.ink); Trend(v) } }
    // Two or three beside each other where there is room.
    val n = if (LocalRoom.current >= 900.dp) 3 else if (LocalRoom.current >= 620.dp) 2 else 1
    if (n == 1) Stack(10) { list.forEach { one(it) } } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { repeat(n) { c -> Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { list.filterIndexed { i, _ -> i % n == c }.forEach { one(it) } } } }
}
