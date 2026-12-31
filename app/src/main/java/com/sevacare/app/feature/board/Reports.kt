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

/** A month or a year in totals, compared with the same days before it. */
@Composable
fun Reports() {
    var period by typing("month"); val was = when (period) { "year" -> "the same months last year"; "last" -> "the month before"; else -> "the same days last month" }
    fun change(now: Long, before: Long) = if (before == 0L || now > before * 6) null else if (now == before) "Same as $was" else "${if (now > before) "Up" else "Down"} ${Math.round(100.0 * kotlin.math.abs(now - before) / before)}% on $was"
    val all = load("reports.get", obj("period" to period)); val sums = all.row?.row("totals")
    Page("Money received", deep = true, big = sums?.let { short(it.n("fromPatients") + it.n("fromInsurers")) }, sub = sums?.let { "${short(it.n("billed"))} billed, ${short(it.n("spent"))} spent" }) {
        Pick("Period", listOf("month" to "This month", "last" to "Last month", "year" to "This financial year"), period) { period = it }
        Show(all) { x -> val t = x.row("totals")!!; val b = x.row("before")!!; val got = t.n("fromPatients") + t.n("fromInsurers"); fun both(k: String) = change(t.n(k), b.n(k))
            Muted("${dayName(x.n("from"))} to ${dayName(x.n("to") - 1)}. Totals only, with no patient names." + if (b.n("billed") == 0L && b.n("outpatients") == 0L) " There is nothing recorded for $was to compare with." else "")
            Stats(Stat("Billed", short(t.n("billed")), "bill", both("billed"), lit = true), Stat("Money received", short(got), "wallet", "${short(t.n("fromInsurers"))} of it from insurers"), Stat("Spent", short(t.n("spent")), "box", both("spent")), Stat("Received less spent", short(got - t.n("spent")), "chart", "Only what is recorded in this app", if (got < t.n("spent")) Tone.Bad else Tone.Plain))
            Stats(Stat("Outpatients", t.s("outpatients"), "doctor", both("outpatients")), Stat("Admitted", t.s("admitted"), "bed", both("admitted")), Stat("Went home", t.s("wentHome"), "door"), Stat("Average stay", t["stayDays"]?.let { "$it days" } ?: "No data yet", "clock"), x.row("ambulance")?.let { a -> Stat("Ambulance trips", a.s("trips"), "ambulance", "${a["urgent"]} emergencies" + (a["minutes"]?.let { ", reached in $it min on average" } ?: "")) })
            Columns({
                Section("What was billed") { Bars(x.rows("billedBy"), "Nothing billed yet") }
                Section("Doctors") { val list = x.rows("doctors"); if (list.isEmpty()) Muted("No visits yet"); Rows(list) { d -> Item { Grow { T(d.s("name"), w = 5); Small(d.s("dept")) }; Muted("${d["opd"]} seen, ${d["ipd"]} admitted") } } }
            }, {
                Section("Where money went") { Bars(x.rows("spentBy"), "No spending recorded") }; Section("How patients paid") { Bars(x.rows("paidBy"), "No payments yet") }
                Section("Insurers") { val list = x.rows("insurers"); if (list.isEmpty()) Muted("No claims yet"); Rows(list) { i -> Item { Grow { T(i.s("name"), w = 5); Small(plural(i.n("claims"), "claim") + if (i.n("rejected") > 0) ", ${i["rejected"]} refused" else "") }; Column(horizontalAlignment = Alignment.End) { Small("Still owes"); T(rupees(i.n("owed")), w = 6) } } } }
            })
        }
    }
}
