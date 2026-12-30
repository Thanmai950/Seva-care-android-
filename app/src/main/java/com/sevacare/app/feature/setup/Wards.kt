package com.sevacare.app.feature.setup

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
import com.sevacare.app.shared.ROOM_NAME

/** Wards, their daily rates and the beds in them. Beds are numbered for you. */
@Composable
fun Wards(x: Row, back: () -> Unit) {
    var open by remember { mutableStateOf<Row?>(null) }; val wards = x.rows("wards")
    Page("Wards and beds", back, kick = "Setup", aside = { Btn("Add a ward", icon = "plus") { open = Row(NOTHING) } }) { if (wards.isEmpty()) Empty("Add your first ward. Its beds are numbered for you", "bed"); Rows(wards) { w -> val beds = w.rows("beds"); Item({ open = w }) { Grow { T(w.s("ward"), w = 6); Small("${ROOM_NAME[w["category"]]}, ${plural(beds.size, "bed")}, ${beds.first()["number"]} to ${beds.last()["number"]}") }; T(rupees(w.n("rate")), w = 6); Icon("right", 18.dp, C.ink2) } } }
    open?.let { w -> val old = w["ward"]; Sheet(old ?: "Add a ward", { open = null }) { Ward(w.takeIf { old != null }, wards.find { it["ward"] == old }) { open = null } } }
}
@Composable
private fun Ward(old: Row?, live: Row?, done: () -> Unit) {
    val d = doer(); val last = old?.rows("beds")?.maxOfOrNull { b -> b.s("number").takeLastWhile { it.isDigit() }.toIntOrNull() ?: 0 }; var ward by typing(old?.s("ward") ?: ""); var kind by typing(old?.get("category") ?: "general"); var rate by typing(typed(old?.n("rate"))); var prefix by typing(old?.rows("beds")?.firstOrNull()?.s("number")?.dropLastWhile { it.isDigit() } ?: ""); var from by typing("${(last ?: 0) + 1}"); var count by typing(if (old != null) "1" else "6")
    val n = count.toIntOrNull() ?: 0; val a = from.toIntOrNull() ?: 1; val p = prefix.uppercase(); fun no(i: Int) = p + i.toString().padStart(2, '0')
    fun add(name: String, category: String, paise: Long?) = d.run("beds.add", obj("ward" to name, "category" to category, "rate" to paise, "prefix" to prefix, "from" to a, "count" to n), "Beds added") { done() }
    val numbers = @Composable { Across(top = true) { Field("Letters before", prefix, { prefix = it }, "For example G", max = 6, modifier = Modifier.weight(1f)); Field("Start at", from, { from = it }, keys = Keys.Number, max = 4, modifier = Modifier.weight(1f)); Field("How many", count, { count = it }, keys = Keys.Number, max = 3, modifier = Modifier.weight(1f)) }; Small(if (n > 0) "Makes ${no(a)}${if (n > 1) " to ${no(a + n - 1)}" else ""}" else "Enter how many beds") }
    Field("Ward name", ward, { ward = it }, if (old != null) null else "For example General ward or First floor"); Pick("Room type", ROOM_NAME.toList(), kind) { kind = it }; Field("Rate for a day", rate, { rate = it }, if (old != null) "People already in a bed keep the rate they were told" else null, Keys.Decimal, prefix = "₹"); if (old == null) numbers()
    Problem(d); Btn(if (old != null) "Save ward" else "Add ward", on = ward.isNotBlank() && toPaise(rate) != null && (old != null || n > 0), busy = d.busy == if (old != null) "ward.save" else "beds.add", full = true) { if (old != null) d.run("ward.save", obj("ward" to old["ward"], "name" to ward, "category" to kind, "rate" to toPaise(rate)), "Ward saved") { done() } else add(ward, kind, toPaise(rate)) }
    if (old != null && live != null) {
        Section("Beds") { Wrap { live.rows("beds").forEach { b -> Row(Modifier.border(1.dp, C.hair, CONTROL).padding(start = 12.dp).heightIn(min = 48.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { T(b.s("number"), w = 5); if (b["status"] == "occupied") Box(Modifier.padding(end = 8.dp)) { Tag("In use") } else IconBtn("close", "Remove bed ${b["number"]}") { d.run("bed.close", obj("id" to b.id), "Bed ${b["number"]} removed") } } } } }
        Section("Add more beds") { numbers(); Btn("Add beds", Look.Plain, busy = d.busy == "beds.add", on = n > 0) { add(old.s("ward"), old.s("category"), old.n("rate")) } }
    }
}
