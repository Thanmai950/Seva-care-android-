package com.sevacare.app.feature.money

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
import com.sevacare.app.shared.ROLE_NAME

private val SAYS = mapOf("draft" to ("Not sent yet" to Tone.Plain), "waiting" to ("Waiting for the chairman" to Tone.Warn), "approved" to ("Approved, ready to pay" to Tone.Good), "paid" to ("Paid" to Tone.Good))
private fun days(x: String?) = "$x ${if (x == "1") "day" else "days"}"

/** One month of salaries: checked by an administrator, approved by the chairman, then paid. */
@Composable
fun Salaries() {
    val app = LocalApp.current; val now = today().take(7); var month by typing(now); val got = load("pay.month", obj("month" to month)); val d = doer(); var who by remember { mutableStateOf<Row?>(null) }; var q by typing(); val admin = app.role == "admin"; val of = obj("month" to month)
    Page("Salaries", deep = true, big = got.row?.let { short(it.n("total")) }, sub = monthName(month) + (got.row?.let { ", ${plural(it.rows("list").size, "person", "people")}" } ?: ""), aside = { Stepper("Month", monthName(month), month >= now) { month = monthPlus(month, it.toLong()) } }) { Show(got) { x -> val all = x.rows("list"); val status = x.s("status"); val total = rupees(x.n("total")); val draft = admin && status == "draft"; val without = x.texts("without"); val top = x.yes("needsChairman")
        if (all.isNotEmpty()) Card {
            Ends { Column { Muted("${plural(all.size, "person", "people")}, in all"); T(total, size = S.head, w = 6) }; SAYS[status]?.let { Tag(it.first, it.second) } }
            if (draft) { Sure(if (top) "Send to the chairman" else "Close this month", "Yes, $total is right", busy = d.busy == "pay.close") { d.run("pay.close", of, if (top) "Sent to the chairman" else "Closed. You can pay now") }; Small("Check leave and unpaid days first. After this, the figures cannot change unless the chairman declines.") }
            if (!admin && status == "waiting") Btn("Decide in Approvals") { app.go("approvals") }
            if (admin && status == "approved") { Sure("Mark all as paid", "Yes, everyone is paid", busy = d.busy == "pay.paid") { d.run("pay.paid", of, "Marked as paid. Everyone can see their payslip") }; Small("Pay through your bank first. This app does not move the money.") }
        } else Empty("Set each person’s monthly salary first. Then this page works out the month for you", "wallet")
        Problem(d); if (all.size > 8) Search(q, { q = it }, "Find a person")
        Rows(all.filter { matches(q, it["name"], ROLE_NAME[it["role"]]) }) { p -> val changes = join(p["unpaid_days"]?.takeIf { it != "0" }?.let { "${days(it)} unpaid" }, p.n("extra").takeIf { it > 0 }?.let { "${rupees(it)} added" }, p.n("cut").takeIf { it > 0 }?.let { "${rupees(it)} taken off" })
            Item(if (draft) ({ who = p }) else null) { Face(p.s("name"), 44.dp); Grow { T(p.s("name"), w = 6); Small("${ROLE_NAME[p["role"]]}. ${if (p.n("duty") > 0) "On duty ${days(p["duty"])}" else "No duty recorded"}" + if (p.n("leave") > 0) ", ${days(p["leave"])} leave" else ""); if (changes.isNotEmpty()) Small(changes, color = C.ink) }; T(rupees(p.n("net")), w = 6); if (draft) Icon("right", 18.dp, C.ink2) } }
        if (without.isNotEmpty() && status == "draft") { Notice((if (without.size > 4) "${without.size} people have" else without.joinToString(", ") + if (without.size == 1) " has" else " have") + " no salary set, so they are not on this list.", Tone.Warn); Btn("Set salaries in Staff", Look.Plain) { app.go("staff") } }
    } }
    who?.let { p -> Sheet(p.s("name"), { who = null }) { PayEdit(p, month, got.row?.n("days") ?: 30) { who = null } } }
}
@Composable
private fun PayEdit(x: Row, month: String, all: Long, done: () -> Unit) {
    val d = doer(); fun some(k: String) = typed(x.num(k)?.takeIf { it > 0 })
    var off by typing(x["unpaid_days"]?.takeIf { it != "0" } ?: ""); var extra by typing(some("extra")); var cut by typing(some("cut")); var note by typing(x.s("note")); val basic = x.n("basic")
    val unpaid = off.ifEmpty { "0" }.toBigDecimalOrNull(); val plus = if (extra.isEmpty()) 0 else toPaise(extra); val less = if (cut.isEmpty()) 0 else toPaise(cut); val net = if (unpaid != null && plus != null && less != null) basic - Math.round(basic * unpaid.toDouble() / all) + plus - less else null
    Amount("Monthly salary", rupees(basic)); Field("Unpaid days", off, { off = it }, if (x.n("leave") > 0) "${days(x["leave"])} of leave this month" else "No leave this month", Keys.Decimal, max = 4); Field("Add", extra, { extra = it }, "Extra shifts, bonus or an allowance", Keys.Decimal, prefix = "₹"); Field("Take off", cut, { cut = it }, "PF, ESI, tax or an advance. Ask your accountant for the amount", Keys.Decimal, prefix = "₹"); Field("Note on the payslip (optional)", note, { note = it })
    Amount("To pay", net?.let(::rupees) ?: "–", true); Send(d, "Save", net != null && net >= 0) { d.run("pay.edit", obj("month" to month, "userId" to x["userId"], "unpaidDays" to unpaid, "extra" to plus, "cut" to less, "note" to note), "Saved") { done() } }
}
