package com.sevacare.app.feature.billing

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

/** Who a patient is waiting for, in one short line for each. */
@Composable
fun Waiting(list: List<Row>) {
    val app = LocalApp.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { list.filter { it["key"] != "care" }.forEach { x -> Wrap { Dot(x["holder"]); Small(app.t(stepWord(x.s("key"))) + if (x["holder"] == "insurer") ", with the insurer" else if (x["holder"] == "insurance") ", with us" else ""); if (x.n("limit") > 0) Wait(x.n("since"), x.n("limit")) } } }
}
/** All open bills. The ones that wait for the billing desk come first. */
@Composable
fun Bills(id: String?) {
    val app = LocalApp.current; val got = load("bills.list"); var q by typing()
    fun final(v: Row) = v.rows("waiting").any { it["key"] == "final_bill" }
    if (id != null) return BillView(id, { app.go("bills") }, desk = got.rows.find { it.id == id }?.let(::final) ?: false)
    fun rank(v: Row) = if (v.rows("waiting").any { it["holder"] == "billing" }) 0 else if (v.yes("ended")) 3 else if (v.yes("locked")) 1 else 2
    Page("Bills", sub = app.info?.s("hospital")) { ShowList(got) { all -> val yours = all.count { rank(it) == 0 }
        Stats(Stat("Left to collect", short(all.sumOf { it.n("due").coerceAtLeast(0) }), "wallet", lit = true), Stat("Open bills", "${all.count { !it.yes("ended") }}", "bill"), Stat("For you now", "$yours", "tasks", if (yours > 0) "At the top of the list" else "Nothing waiting", if (yours > 0) Tone.Bad else Tone.Good), Stat("Advances held", short(all.sumOf { (-it.n("due")).coerceAtLeast(0) }), "check"))
        if (all.size > 6) Search(q, { q = it }, "Find a bill", "Name, bed or hospital number"); if (all.isEmpty()) Empty("No open bills")
        val list = all.filter { val p = it.row("patient"); matches(q, p?.get("name"), p?.get("uhid"), it.row("bed")?.get("number")) }.sortedBy(::rank)
        Rows(list) { v -> val p = v.row("patient")!!; val due = v.n("due")
            @Composable fun who(m: Modifier) = Row(m, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Face(p.s("name"), 44.dp); Column { T(p.s("name"), w = 6); Small("${v.row("bed")?.get("number") ?: "Token ${v["token"]}"}, ${p["uhid"]}") } }
            @Composable fun state(m: Modifier) = Box(m) { if (v.yes("ended")) Tag("Paid and closed", Tone.Good, "check") else Waiting(v.rows("waiting")) }
            @Composable fun money(m: Modifier) = Row(m, Arrangement.SpaceBetween) { Column { Small("Total"); T(rupees(v.n("total"))) }; Column(horizontalAlignment = Alignment.End) { Small(if (due < 0) "Advance held" else "Left to pay"); T(rupees(kotlin.math.abs(due)), w = 6) } }
            val open = Modifier.clickable(role = Role.Button) { app.go("bills", v.id) }.padding(16.dp)
            if (roomy) Row(open, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { who(Modifier.weight(1f)); state(Modifier.weight(1.3f)); money(Modifier.width(230.dp)) } else Column(open, Arrangement.spacedBy(8.dp)) { who(Modifier); state(Modifier); money(Modifier.fillMaxWidth()) }
        }
    } }
}
