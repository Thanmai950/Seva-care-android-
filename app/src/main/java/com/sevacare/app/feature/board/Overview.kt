package com.sevacare.app.feature.board

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.foundation.shape.RoundedCornerShape

val MONEY_NAMES = mapOf("room" to "Rooms", "doctor" to "Doctors", "nursing" to "Nursing", "procedure" to "Operations and procedures", "lab" to "Lab tests", "scan" to "Scans", "medicine" to "Medicines", "supplies" to "Supplies", "blood" to "Blood", "discount" to "Discounts given", "cash" to "Cash", "upi" to "UPI", "card" to "Card", "cheque" to "Cheque", "netbanking" to "Net banking", "salaries" to "Salaries", "medicines" to "Medicines", "equipment" to "Equipment", "rent" to "Rent", "power_water" to "Power and water", "repairs" to "Repairs", "food" to "Food", "other" to "Other")

class Fact(val label: String, val value: String, val note: String? = null, val bad: Boolean = false)
/** Large numbers in a row, or two by two on a phone. */
@Composable fun Facts(vararg list: Fact) = Tiles(list.toList(), 150.dp, 16) { f -> Column(Modifier.semantics(true) {}) { Small(f.label); T(f.value, size = S.head, w = 6); f.note?.let { Small(it, color = if (f.bad) C.bad else C.ink2, w = if (f.bad) 5 else 4) } } }
/** Bars in one colour, each with its own number, so nothing depends on colour or on guessing a length. */
@Composable
fun Bars(rows: List<Row>, empty: String) = Stack(12) { if (rows.isEmpty()) Muted(empty); val most = rows.maxOfOrNull { kotlin.math.abs(it.n("amount")) }?.coerceAtLeast(1) ?: 1; rows.forEach { r -> Stack(4) { Across { T(MONEY_NAMES[r["key"]] ?: r.s("key"), Modifier.weight(1f)); T(rupees(r.n("amount")), w = 5) }; Meter(kotlin.math.abs(r.n("amount")).toFloat() / most) } } }

/** The hospital this minute, for administrators, the board and the chairman. */
@Composable
fun Overview() {
    val app = LocalApp.current
    Page("Today") { Show(load("board.overview")) { x -> val wards = x.rows("wards"); val money = x.row("money")!!; val opd = x.row("opd")!!; val claims = x.row("claims")!!; val help = x.row("help")!!; val waits = x.rows("waits"); val late = waits.sumOf { it.n("late") }; val exit = x.num("exitMinutes")
        Facts(Fact("Beds in use", "${wards.sumOf { it.n("occupied") }} of ${wards.sumOf { it.n("total") }}"), Fact("Outpatients seen", "${opd["seen"]} of ${opd["total"]}"), Fact("Claims with insurers", claims.s("withInsurer"), if (claims.n("late") > 0) "${claims["late"]} past the time limit" else "None past the time limit", claims.n("late") > 0), Fact("Bills running", short(money.n("running")), "${short(money.n("owed"))} left to collect"))
        Columns({ Section(if (late > 0) "${plural(late, "patient is", "patients are")} waiting too long" else "No patient is waiting too long") { if (waits.isEmpty()) Empty("No one is waiting for a department"); Rows(waits) { w -> Item { Dot(w["holder"]); Grow { T(app.t("h_${w["holder"]}"), w = 6); Small("${w["count"]} waiting, longest ${app.span(w.n("longest"))}") }; if (w.n("late") > 0) Tag("${w["late"]} late", Tone.Bad, "alert") else Tag("In time", Tone.Good, "check") } } } },
            { Section("Beds by ward") { wards.forEach { w -> Stack(4) { Across { T(w.s("ward"), Modifier.weight(1f)); Muted("${w["occupied"]} of ${w["total"]}" + if (w.n("cleaning") > 0) ", ${w["cleaning"]} cleaning" else "") }; Meter(w.n("occupied").toFloat() / w.n("total").coerceAtLeast(1)) } } } })
        Section("Money received, last 7 days") { Week(x.rows("days")) }
        Facts(Fact("Fit to go home until out of the door", exit?.let(app::span) ?: "No data yet", if (x.n("exitCount") > 0) "Average of the last ${x["exitCount"]}" else "Shows after the first discharge"), Fact("Help requests open", help.s("open"), if (help.n("late") > 0) "${help["late"]} late" else "All in time", help.n("late") > 0), Fact("Owed by insurers", short(money.n("atInsurers")), "Approved, not yet received"))
    } }
}
@Composable
private fun Week(days: List<Row>) {
    val most = days.maxOfOrNull { it.n("amount") }?.coerceAtLeast(1) ?: 1; val told = days.joinToString(". ") { "${dateLabel(it.s("day"))}: ${rupees(it.n("amount"))}" }
    Column(Modifier.clearAndSetSemantics { contentDescription = told }) {
        Row(Modifier.fillMaxWidth().height(190.dp), Arrangement.spacedBy(if (roomy) 24.dp else 6.dp), Alignment.Bottom) { days.forEachIndexed { i, x -> val n = x.n("amount"); val now = i == days.lastIndex; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Small(if (n > 0) short(n) else "–", color = C.ink, w = if (now) 6 else 4, lines = 1); Box(Modifier.widthIn(max = 44.dp).fillMaxWidth().height(if (n > 0) (150f * n / most).coerceAtLeast(3f).dp else 0.dp).background(if (now) C.plum else Color(0xFFB9A0B3), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))) } } }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.soft)); Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(if (roomy) 24.dp else 6.dp)) { days.forEachIndexed { i, x -> Small(if (i == days.lastIndex) "Today" else dateLabel(x.s("day")).substringBefore(','), Modifier.weight(1f), align = TextAlign.Center, lines = 1) } }
    }
}
