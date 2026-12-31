package com.sevacare.app.feature.board

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.foundation.shape.RoundedCornerShape

val MONEY_NAMES = mapOf("room" to "Rooms", "doctor" to "Doctors", "nursing" to "Nursing", "procedure" to "Operations and procedures", "lab" to "Lab tests", "scan" to "Scans", "medicine" to "Medicines", "supplies" to "Supplies", "blood" to "Blood", "discount" to "Discounts given", "cash" to "Cash", "upi" to "UPI", "card" to "Card", "cheque" to "Cheque", "netbanking" to "Net banking", "salaries" to "Salaries", "medicines" to "Medicines", "equipment" to "Equipment", "rent" to "Rent", "power_water" to "Power and water", "repairs" to "Repairs", "food" to "Food", "other" to "Other")

private val WHO = mapOf("doctor" to "doctor", "nurse" to "bell", "lab" to "lab", "imaging" to "scan", "pharmacy" to "pill", "billing" to "bill", "insurance" to "shield", "insurer" to "shield", "support" to "wheelchair", "family" to "family", "reception" to "staff")
class Fact(val label: String, val value: String, val note: String? = null, val bad: Boolean = false, val icon: String? = null)
/** Numbers that matter, each on its own card: in a row, or two by two on a phone. */
@Composable fun Facts(vararg list: Fact) = Tiles(list.toList(), 150.dp, 12, fill = true) { f -> Block(Modifier.semantics(true) {}) { Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) { Row(Modifier.heightIn(min = if (f.icon != null) 46.dp else 0.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { f.icon?.let { Tile(it) }; Small(f.label, w = 5) }; T(f.value, size = S.title, w = 8); f.note?.let { Small(it, color = if (f.bad) C.bad else C.ink2, w = if (f.bad) 6 else 4) } } } }
/** Bars in one colour, each with its own number, so nothing depends on colour or on guessing a length. */
@Composable
fun Bars(rows: List<Row>, empty: String) = Stack(12) { if (rows.isEmpty()) Muted(empty); val most = rows.maxOfOrNull { kotlin.math.abs(it.n("amount")) }?.coerceAtLeast(1) ?: 1; rows.forEach { r -> Stack(4) { Across { T(MONEY_NAMES[r["key"]] ?: r.s("key"), Modifier.weight(1f)); T(rupees(r.n("amount")), w = 5) }; Meter(kotlin.math.abs(r.n("amount")).toFloat() / most) } } }

/** The hospital this minute, for administrators, the board and the chairman. */
@Composable
fun Overview() {
    val app = LocalApp.current
    val got = load("board.overview"); val o = got.row; val all = o?.rows("wards")?.sumOf { it.n("total") } ?: 0; val used = o?.rows("wards")?.sumOf { it.n("occupied") } ?: 0; val slow = o?.rows("waits")?.sumOf { it.n("late") } ?: 0
    Page("Received today", deep = true, big = o?.let { short(it.rows("days").lastOrNull()?.n("amount") ?: 0) }, sub = o?.let { "${it.row("opd")?.get("seen")} of ${it.row("opd")?.get("total")} outpatients seen, ${if (all > 0) 100 * used / all else 0}% of beds in use" }, alert = if (slow > 0) "$slow waiting too long" else null) { Show(got) { x -> val wards = x.rows("wards"); val money = x.row("money")!!; val opd = x.row("opd")!!; val claims = x.row("claims")!!; val help = x.row("help")!!; val waits = x.rows("waits"); val late = waits.sumOf { it.n("late") }; val exit = x.num("exitMinutes")
        Facts(Fact("Beds in use", "${wards.sumOf { it.n("occupied") }} of ${wards.sumOf { it.n("total") }}", icon = "bed"), Fact("Outpatients seen", "${opd["seen"]} of ${opd["total"]}", icon = "doctor"), Fact("Claims with insurers", claims.s("withInsurer"), if (claims.n("late") > 0) "${claims["late"]} past the time limit" else "None past the time limit", claims.n("late") > 0, "shield"), Fact("Bills running", short(money.n("running")), "${short(money.n("owed"))} left to collect", icon = "bill"))
        Columns({ Section("Money received, last 7 days") { Week(x.rows("days")) } }, { Section("Beds by ward") { val all = wards.sumOf { it.n("total") }.coerceAtLeast(1); val share = (100 * wards.sumOf { it.n("occupied") } / all).toInt()
                Box(Modifier.align(Alignment.CenterHorizontally).size(132.dp).clearAndSetSemantics {}, Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 15.dp.toPx(); val o = androidx.compose.ui.geometry.Offset(w / 2, w / 2); val z = androidx.compose.ui.geometry.Size(size.width - w, size.height - w); drawArc(C.hair, 0f, 360f, false, o, z, style = Stroke(w)); drawArc(C.brand, -90f, 3.6f * share, false, o, z, style = Stroke(w, cap = StrokeCap.Round)) }; Column(horizontalAlignment = Alignment.CenterHorizontally) { T("$share%", size = S.title, w = 8); Small("in use") } }
                wards.forEach { w -> Stack(4) { Across { T(w.s("ward"), Modifier.weight(1f)); Muted("${w["occupied"]} of ${w["total"]}" + if (w.n("cleaning") > 0) ", ${w["cleaning"]} cleaning" else "") }; Meter(w.n("occupied").toFloat() / w.n("total").coerceAtLeast(1)) } } } })
        Section(if (late > 0) "${plural(late, "patient is", "patients are")} waiting too long" else "No patient is waiting too long") { if (waits.isEmpty()) Empty("No one is waiting for a department"); Rows(waits) { w -> Item { Tile(WHO[w["holder"]] ?: "clock"); Grow { T(app.t("h_${w["holder"]}"), w = 6); Small("${w["count"]} waiting, longest ${app.span(w.n("longest"))}") }; if (w.n("late") > 0) Tag("${w["late"]} late", Tone.Bad, "alert") else Tag("In time", Tone.Good, "check") } } }
        Facts(Fact("Fit to go home until out of the door", exit?.let(app::span) ?: "No data yet", if (x.n("exitCount") > 0) "Average of the last ${x["exitCount"]}" else "Shows after the first discharge", icon = "door"), Fact("Help requests open", help.s("open"), if (help.n("late") > 0) "${help["late"]} late" else "All in time", help.n("late") > 0, "bell"), Fact("Owed by insurers", short(money.n("atInsurers")), "Approved, not yet received", icon = "wallet"))
    } }
}
@Composable
private fun Week(days: List<Row>) {
    val most = days.maxOfOrNull { it.n("amount") }?.coerceAtLeast(1) ?: 1; val told = days.joinToString(". ") { "${dateLabel(it.s("day"))}: ${rupees(it.n("amount"))}" }
    Column(Modifier.clearAndSetSemantics { contentDescription = told }) {
        Row(Modifier.fillMaxWidth().height(190.dp), Arrangement.spacedBy(if (roomy) 24.dp else 6.dp), Alignment.Bottom) { days.forEachIndexed { i, x -> val n = x.n("amount"); val now = i == days.lastIndex; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Small(if (n > 0) short(n) else "–", color = C.ink, w = if (now) 6 else 4, lines = 1); Box(Modifier.widthIn(max = 44.dp).fillMaxWidth().height(if (n > 0) (150f * n / most).coerceAtLeast(3f).dp else 0.dp).background(if (now) C.brand else C.onBrand, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))) } } }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.hair)); Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(if (roomy) 24.dp else 6.dp)) { days.forEachIndexed { i, x -> Small(if (i == days.lastIndex) "Today" else dateLabel(x.s("day")).substringBefore(','), Modifier.weight(1f), align = TextAlign.Center, lines = 1) } }
    }
}
