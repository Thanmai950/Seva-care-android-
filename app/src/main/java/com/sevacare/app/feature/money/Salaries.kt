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
    val app = LocalApp.current; val now = today().take(7); var month by typing(now); val got = load("pay.month", obj("month" to month)); val d = doer(); var who by remember { mutableStateOf<Row?>(null) }; var rules by remember { mutableStateOf(false) }; var q by typing(); val admin = app.role == "admin"; val of = obj("month" to month)
    Page("Salaries", deep = true, big = got.row?.let { short(it.n("total")) }, sub = monthName(month) + (got.row?.let { ", ${plural(it.rows("list").size, "person", "people")}" } ?: ""), aside = { Stepper("Month", monthName(month), month >= now) { month = monthPlus(month, it.toLong()) } }) { Show(got) { x -> val all = x.rows("list"); val status = x.s("status"); val total = rupees(x.n("total")); val draft = admin && status == "draft"; val without = x.texts("without"); val top = x.yes("needsChairman")
        if (all.isNotEmpty()) Card {
            Ends { Column { Muted("${plural(all.size, "person", "people")}, in all"); T(total, size = S.head, w = 6) }; SAYS[status]?.let { Tag(it.first, it.second) } }
            if (draft) { Sure(if (top) "Send to the chairman" else "Close this month", "Yes, $total is right", busy = d.busy == "pay.close") { d.run("pay.close", of, if (top) "Sent to the chairman" else "Closed. You can pay now") }; Small("Check leave and unpaid days first. After this, the figures cannot change unless the chairman declines.") }
            if (!admin && status == "waiting") Btn("Decide in Approvals") { app.go("approvals") }
            if (admin && status == "approved") { Sure("Mark all as paid", "Yes, everyone is paid", busy = d.busy == "pay.paid") { d.run("pay.paid", of, "Marked as paid. Everyone can see their payslip") }; Small("Pay through your bank first. This app does not move the money.") }
        } else Empty("Set each person’s monthly salary first. Then this page works out the month for you", "wallet")
        val dues = x.row("dues"); if (dues != null && dues.n("total") > 0) Section("PF, ESI and tax") { listOf("Provident fund (PF)" to "pf", "ESI, health insurance" to "esi", "Professional tax" to "pt", "Income tax (TDS)" to "tax").forEach { (name, k) -> if (dues.n(k) > 0) Amount(name, rupees(dues.n(k))) }; val sum = rupees(dues.n("total")); Amount("To pay on top of salaries", sum, true)
            val paid = x.num("duesPaid"); if (paid != null) Tag("Paid ${dayTime(paid)}", Tone.Good, "check") else if (admin && status == "paid") Sure("Mark PF, ESI and tax as paid", "Yes, $sum is paid", busy = d.busy == "pay.dues") { d.run("pay.dues", of, "Marked as paid and added to Spending") } }
        if (admin) Btn("Salary rules", Look.Line, "setup") { rules = true }
        Problem(d); if (all.size > 8) Search(q, { q = it }, "Find a person")
        Rows(all.filter { matches(q, it["name"], ROLE_NAME[it["role"]]) }) { p -> val changes = join(p["unpaid_days"]?.takeIf { it != "0" }?.let { "${days(it)} unpaid" }, p.n("extra").takeIf { it > 0 }?.let { "${rupees(it)} added" }, (p.n("cut") + p.n("pf") + p.n("esi") + p.n("pt") + p.n("tax")).takeIf { it > 0 }?.let { "${rupees(it)} taken off" })
            Item(if (draft) ({ who = p }) else null) { Face(p.s("name"), 44.dp); Grow { T(p.s("name"), w = 6); Small("${ROLE_NAME[p["role"]]}. ${if (p.n("duty") > 0) "On duty ${days(p["duty"])}" else "No duty recorded"}" + if (p.n("leave") > 0) ", ${days(p["leave"])} leave" else ""); if (changes.isNotEmpty()) Small(changes, color = C.ink) }; T(rupees(p.n("net")), w = 6); if (draft) Icon("right", 18.dp, C.ink2) } }
        if (without.isNotEmpty() && status == "draft") { Notice((if (without.size > 4) "${without.size} people have" else without.joinToString(", ") + if (without.size == 1) " has" else " have") + " no salary set, so they are not on this list.", Tone.Warn); Btn("Set salaries in Staff", Look.Plain) { app.go("staff") } }
    } }
    who?.let { p -> Sheet(p.s("name"), { who = null }) { PayEdit(p, month) { who = null } } }
    if (rules) Sheet("Salary rules", { rules = false }) { PayRules { rules = false } }
}
@Composable
private fun PayEdit(x: Row, month: String, done: () -> Unit) {
    val d = doer(); fun some(k: String) = typed(x.num(k)?.takeIf { it > 0 })
    var off by typing(x["unpaid_days"]?.takeIf { it != "0" } ?: ""); var extra by typing(some("extra")); var cut by typing(some("cut")); var tax by typing(typed(x.num("tax_set"))); var note by typing(x.s("note")); val basic = x.n("basic")
    val unpaid = off.ifEmpty { "0" }.toBigDecimalOrNull(); val plus = if (extra.isEmpty()) 0 else toPaise(extra); val less = if (cut.isEmpty()) 0 else toPaise(cut); val duty = if (tax.isEmpty()) null else toPaise(tax)
    val input = if (unpaid != null && plus != null && less != null) arrayOf<Pair<String, Any?>>("month" to month, "userId" to x["userId"], "unpaidDays" to unpaid, "extra" to plus, "cut" to less, "tax" to duty) else null
    // The hospital works it out, so this is exactly what will be saved. The last figures stay while a new number is typed.
    val live = load("pay.try", input?.let { obj(*it) }); var sum by remember { mutableStateOf<Row?>(null) }; LaunchedEffect(live.row) { live.row?.let { sum = it } }; val net = sum?.n("net")?.takeIf { input != null && live.error == null }
    Amount("Monthly salary", rupees(basic)); Field("Unpaid days", off, { off = it }, if (x.n("leave") > 0) "${days(x["leave"])} of leave this month" else "No leave this month", Keys.Decimal, max = 4); Field("Add", extra, { extra = it }, "Extra shifts, bonus or an allowance", Keys.Decimal, prefix = "₹"); Field("Take off", cut, { cut = it }, "An advance or a loan. PF, ESI and tax are worked out below", Keys.Decimal, prefix = "₹"); Field("Income tax for the month (optional)", tax, { tax = it }, "Leave it empty to use the app’s estimate", Keys.Decimal, prefix = "₹"); Field("Note on the payslip (optional)", note, { note = it })
    sum?.let { s -> Stack(6) { listOf("Unpaid days" to -s.n("unpaid"), "Provident fund (PF)" to -s.n("pf"), "ESI, health insurance" to -s.n("esi"), "Professional tax" to -s.n("pt"), "Income tax (TDS)" to -s.n("tax"), "Added by the hospital: PF and ESI" to s.n("er_pf") + s.n("er_esi")).forEach { (name, n) -> if (n != 0L) Amount(name, rupees(n)) } } }; live.error?.let { Notice(it) }
    Amount("To pay", net?.let(::rupees) ?: "–", true); Send(d, "Save", net != null && net >= 0) { d.run("pay.edit", obj(*input!!, "note" to note), "Saved") { done() } }
}

/** Which deductions the hospital makes, and their limits. */
@Composable
private fun PayRules(done: () -> Unit) {
    val got = load("pay.rules"); Show(got) { x -> val r = x.row("rules")!!; val d = doer()
        var pf by remember { mutableStateOf(r.yes("pf")) }; var esi by remember { mutableStateOf(r.yes("esi")) }; var pt by remember { mutableStateOf(r.yes("pt")) }; var tax by remember { mutableStateOf(r.yes("tax")) }
        var wages by typing(r.s("wages")); var pfMax by typing(typed(r.num("pf_max"))); var esiMax by typing(typed(r.num("esi_max"))); var ptFrom by typing(typed(r.num("pt_from"))); var ptMonth by typing(typed(r.num("pt_month"))); var ptFeb by typing(typed(r.num("pt_feb")))
        Muted("Filled in with India’s figures of December 2026, with Karnataka’s professional tax. Ask your accountant to confirm them.")
        Toggle("Provident fund (PF)", pf, "12% from the person and 12% from the hospital") { pf = it }; Toggle("ESI, health insurance", esi, "0.75% from the person and 3.25% from the hospital") { esi = it }; Toggle("Professional tax", pt, "A fixed amount each month, set by the state") { pt = it }; Toggle("Income tax (TDS)", tax, "An estimate by the new tax rules. You can type another amount for each person") { tax = it }
        Field("Part of the salary that counts as wages, %", wages, { wages = it }, "By law at least 50", Keys.Number, max = 3); if (pf) Field("PF is taken on wages up to", pfMax, { pfMax = it }, keys = Keys.Decimal, prefix = "₹"); if (esi) Field("ESI is for wages up to", esiMax, { esiMax = it }, keys = Keys.Decimal, prefix = "₹")
        if (pt) { Field("Professional tax starts at a salary of", ptFrom, { ptFrom = it }, keys = Keys.Decimal, prefix = "₹"); Field("Professional tax each month", ptMonth, { ptMonth = it }, keys = Keys.Decimal, prefix = "₹"); Field("Professional tax in February", ptFeb, { ptFeb = it }, keys = Keys.Decimal, prefix = "₹") }
        fun p(s: String) = toPaise(s) ?: 0
        Send(d, "Save", wages.isNotBlank()) { d.run("pay.rules.save", obj("pf" to pf, "esi" to esi, "pt" to pt, "tax" to tax, "wages" to wages.toLong(), "pf_max" to p(pfMax), "esi_max" to p(esiMax), "pt_from" to p(ptFrom), "pt_month" to p(ptMonth), "pt_feb" to p(ptFeb)), "Saved") { done() } }
    }
}
