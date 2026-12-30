package com.sevacare.app.feature.orders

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

/** What doctors have ordered, the oldest first: medicines at the pharmacy, tests at the lab. */
@Composable
fun Orders() {
    val app = LocalApp.current; val lab = app.role == "lab"; val got = load("orders.list"); val d = doer(); var result by remember { mutableStateOf<Row?>(null) }
    val todo = got.row?.rows("orders")?.filter { it["status"] != "done" }; val late = todo?.count { since(it.n("created_at")) > (if (lab) 60 else 15) } ?: 0
    Page(if (lab) "Tests" else "Medicines", big = todo?.size?.toString(), sub = if (lab) "waiting for a sample or a result" else "waiting to be given out", alert = if (late > 0) "$late late" else null) { Show(got) { x -> val all = x.rows("orders"); val (done, todo) = all.partition { it["status"] == "done" }; Problem(d)
        x.rows("returns").takeIf { it.isNotEmpty() }?.let { Section("Going home: take back unused medicines") { it.forEach { v -> val unused = v.rows("unused"); Card { T(join(v.row("patient")?.get("name"), v.row("bed")?.get("number")), w = 6); Muted(unused.joinToString(", ") { "${it["qty"]} × ${it["name"]}" }.ifEmpty { "Nothing to return" }); Btn(if (unused.isNotEmpty()) "Returned, credit the bill" else "Nothing to return", Look.Line, busy = d.busy == v.id) { d.run("returns.accept", obj("visitId" to v.id), "Done. Billing has been told", v.id) } } } } }
        Section("Waiting, ${todo.size}") { if (todo.isEmpty()) Empty("Nothing waiting"); Rows(todo) { o -> OrderLine(o, lab, d) { result = o } } }
        if (done.isNotEmpty()) Section("Finished") { done.forEach { o -> Across { Muted("${o["name"]}, ${o.row("patient")?.get("name")}", Modifier.weight(1f)); Small(dayTime(o.n("done_at"))) } } }
    } }
    result?.let { o -> Sheet("${o["name"]}, ${o.row("patient")?.get("name")}", { result = null }) { ResultForm(o.id) { result = null } } }
}
@Composable
private fun OrderLine(o: Row, lab: Boolean, d: Doer, result: () -> Unit) {
    val p = o.row("patient")!!; val i = o.row("details") ?: Row(NOTHING); val id = obj("id" to o.id); val allergies = p.texts("allergies"); val short = o.n("stock") < o.n("need")
    val about = @Composable { m: Modifier -> Column(m) { Lead(o.s("name")); Muted("${p["name"]}, ${o.row("bed")?.get("number") ?: "outpatient"}"); if (!lab) { Small("${o["need"]} needed, ${o["stock"]} in stock. ${i["dose"]} at ${i.texts("times").joinToString(", ")} for ${i["days"]} days", color = if (short) C.bad else C.ink2); if (allergies.isNotEmpty()) Small("Allergic to ${allergies.joinToString(", ")}", color = C.bad, w = 5) } } }
    val act = @Composable { Beside { Wait(o.n("created_at"), if (lab) 60 else 15)
        if (!lab) Btn("Given out", busy = d.busy == o.id, a11y = "Given out: ${o["name"]} for ${p["name"]}") { d.run("order.dispense", id, "Added to the bill", o.id) }
        else if (o["status"] == "open") { val take = if (o["kind"] == "scan") "Start scan" else "Sample taken"; Btn(take, Look.Plain, busy = d.busy == o.id, a11y = "$take for ${o["name"]}, ${p["name"]}") { d.run("order.take", id, tag = o.id) } }
        else Btn("Enter result", a11y = "Enter result for ${o["name"]}, ${p["name"]}", press = result) } }
    if (roomy) Across(Modifier.padding(16.dp)) { about(Modifier.weight(1f)); act() } else Stack(8, Modifier.padding(16.dp)) { about(Modifier); act() }
}
@Composable
private fun ResultForm(id: String, done: () -> Unit) {
    val d = doer(); var result by typing(); var plain by typing(); var flagged by remember { mutableStateOf(false) }
    Field("Result", result, { result = it }, "Numbers with units and the usual range", many = true); Field("What it means, in plain words (optional)", plain, { plain = it }, "The patient reads this first", many = true); Toggle("Outside the usual range", flagged, "Alerts the doctor right away") { flagged = it }
    Send(d, "Send result", result.isNotBlank()) { d.run("order.result", obj("id" to id, "result" to result, "plain" to plain, "flagged" to flagged), "Result sent") { done() } }
}
/** Medicines in stock. What has to be ordered is at the top. */
@Composable
fun Stock() {
    val got = load("stock.list"); val d = doer(); var q by typing(); var item by remember { mutableStateOf<Row?>(null) }; fun low(x: Row) = x.n("stock") <= x.n("reorder")
    val low = got.row?.rows("items")?.count(::low) ?: 0
    Page("Stock", big = got.row?.rows("items")?.size?.toString(), sub = "medicines on the shelf", alert = if (low > 0) "$low to order" else null) { Show(got) { x -> val all = x.rows("items"); if (all.size > 8) Search(q, { q = it }, "Find a medicine")
        Rows(all.filter { matches(q, it["label"]) }.sortedByDescending(::low)) { m -> val e = m["expiry"]; val old = e != null && e < x.s("today")
            Ends(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { Column { T(m.s("label"), w = 6); Small(if (e == null) "None received yet" else (if (old) "Expired " else "Expires ") + monthShort(e.take(10)), color = if (old) C.bad else C.ink2) }; Beside { if (low(m)) Tag("Order more", Tone.Bad, "alert"); T(grouped(m.n("stock")), w = 6); Btn("Receive", Look.Quiet, a11y = "Receive ${m["label"]}") { d.error = null; item = m } } } }
    } }
    item?.let { x -> Sheet("Receive ${x["label"]}", { item = null }) { var qty by typing(); var expiry by typing(); Field("Units received", qty, { qty = it }, keys = Keys.Number, max = 7); DateField("Expiry date", expiry, { expiry = it }, min = today()); Send(d, "Add to stock", (qty.toIntOrNull() ?: 0) > 0 && expiry.isNotEmpty()) { d.run("stock.receive", obj("id" to x.id, "qty" to qty.toInt(), "expiry" to expiry), "Stock added") { item = null } } } }
}
