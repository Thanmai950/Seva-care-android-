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

private val KIND = mapOf("discount" to "Discount", "salaries" to "Salaries", "spending" to "Spending")

/** Money and leave that need a yes or a no. */
@Composable
fun Approvals() {
    val app = LocalApp.current; val got = load("requests.list"); val leaves = load("leaves.list"); val d = doer(); val chair = app.role == "chairman"; var set by remember { mutableStateOf(false) }
    val wait = got.row?.let { it.rows("list").count { r -> r["status"] == "open" } + leaves.rows.count { l -> l["status"] == "asked" } }
    Page("Approvals", deep = true, big = wait?.toString(), sub = "waiting for a decision", aside = if (chair) ({ Btn("Change limit", Look.Plain, "setup") { d.error = null; set = true } }) else null) { Show(got) { x -> val limit = x.num("limit"); val (open, past) = x.rows("list").partition { it["status"] == "open" }; val asked = leaves.rows.filter { it["status"] == "asked" }
        Muted(if (limit == null) "There is no limit set, so an administrator can approve any amount." else "${if (chair) "You decide" else "The chairman decides"} on anything above ${rupees(limit)}."); if (!set) Problem(d); if (open.isEmpty() && asked.isEmpty()) Empty("Nothing is waiting for a decision")
        open.forEach { r -> val amount = rupees(r.n("amount")); Card {
            Ends { Tag(KIND[r["kind"]] ?: "Spending"); Small("${r["by"]}, ${dayTime(r.n("created_at"))}") }; Column { T(amount, size = S.title, w = 6); T(r.s("reason")); r.row("bill")?.let { Small("Patient ${r["uhid"]}. Bill ${rupees(it.n("total"))}, left to pay ${rupees(it.n("due"))}") } }
            if (r.yes("mine")) Wrap { Btn("Approve", busy = d.busy == r.id, a11y = "Approve $amount") { d.run("request.decide", obj("id" to r.id, "ok" to true), "Approved", r.id) }; if (r["kind"] == "salaries") Btn("See each person", Look.Plain) { app.go("salaries") }; Btn("Decline", Look.Plain, busy = d.busy == r.id + "n", a11y = "Decline $amount") { d.run("request.decide", obj("id" to r.id, "ok" to false), "Declined", r.id + "n") } } else Tag("Waiting for someone else to decide", icon = "clock")
        } }
        if (asked.isNotEmpty()) Section("Leave") { asked.forEach { l -> val n = l.n("bookings"); Card { Column { T(l.s("name"), w = 6); T("${dateLabel(l.s("from_day"))} to ${dateLabel(l.s("to_day"))}${l["reason"]?.let { ". $it" } ?: ""}") }; if (n > 0) Notice("$n ${if (n == 1L) "patient is" else "patients are"} booked on these days. The front desk will be asked to move them", Tone.Warn)
            Wrap { Btn("Approve", busy = d.busy == l.id, a11y = "Approve leave for ${l["name"]}") { d.run("leave.decide", obj("id" to l.id, "ok" to true), "Leave approved", l.id) }; Btn("Decline", Look.Plain, busy = d.busy == l.id + "n", a11y = "Decline leave for ${l["name"]}") { d.run("leave.decide", obj("id" to l.id, "ok" to false), "Leave declined", l.id + "n") } } } } }
        if (past.isNotEmpty()) Section("Decided") { Rows(past) { r -> Item { Grow { T("${rupees(r.n("amount"))}, ${r["reason"]}", w = 5); Small("${r["decider"]}, ${dayTime(r.n("decided_at"))}") }; if (r["status"] == "approved") Tag("Approved", Tone.Good) else Tag("Declined") } } }
    } }
    if (set) Sheet("Approval limit", { set = false }) { var limit by typing(typed(got.row?.num("limit"))); Field("You decide above", limit, { limit = it }, "Leave empty to let an administrator decide on any amount", Keys.Number, prefix = "₹"); Send(d, "Save", limit.isEmpty() || (toPaise(limit) ?: 0) > 0) { d.run("limit.set", obj("amount" to toPaise(limit)), "Limit saved") { set = false } } }
}
