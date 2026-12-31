package com.sevacare.app.feature.insurance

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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.sevacare.app.feature.billing.ClaimLog
import com.sevacare.app.shared.ROOM_NAME
import com.sevacare.app.ui.*

private val SAYS = mapOf("pre_sent" to "First approval", "final_sent" to "Final approval", "pre_ok" to "First approval given", "final_ok" to "Approved, to pay", "settled" to "Paid", "rejected" to "Refused")
private fun group(x: Row) = if (x["query"] != null || x["stage"] == "pre_ok") "hospital" else if (x["stage"] in listOf("pre_sent", "final_sent")) "you" else "done"

/** Said on every page of a company, so nobody takes the sample for the real one. */
@Composable private fun OnlySample(company: String) = Notice("Sample only. $company is not connected to this app and decides nothing here. No real money moves.", Tone.Plain, "shield")

/** What the hospital has sent, the one closest to its time limit on top. */
@Composable
fun Company(id: String?) {
    val app = LocalApp.current; val got = load("insurer.claims"); var q by typing(); val x = got.row; val all = x?.rows("claims") ?: emptyList(); val company = x?.s("company") ?: ""
    all.find { it.id == id }?.let { return CompanyClaim(it, company) }
    val you = all.filter { group(it) == "you" }; val late = you.count { c -> c.num("clock_at")?.let { since(it) > c.n("clock_min") } == true }
    Page("Claims", sub = if (x != null) "$company, sample" else null) { Show(got) { OnlySample(company)
        Stats(Stat("For you to answer", "${you.size}", "shield", lit = true), Stat("Late", "$late", "clock", if (late > 0) "Past the time limit" else "All in time", if (late > 0) Tone.Bad else Tone.Good), Stat("To pay", short(all.filter { it["stage"] == "final_ok" }.sumOf { it.n("final_ok") }), "wallet"))
        if (all.size > 6) Search(q, { q = it }, "Find a claim", "Name or policy number")
        val groups = listOf("you" to "For you to answer", "hospital" to "With the hospital", "done" to "Finished").map { (key, name) -> name to all.filter { group(it) == key && matches(q, it.row("patient")?.get("name"), it["policyNo"]) }.sortedBy { it.num("clock_at") ?: Long.MAX_VALUE } }
        @Composable fun column(g: Pair<String, List<Row>>) = Section("${g.first}, ${g.second.size}") { if (g.second.isEmpty()) Muted("Nothing here"); g.second.forEach { c -> Card(press = { app.go("company", c.id) }) {
            val name = c.row("patient")!!.s("name"); Across { Face(name, 44.dp); T(name, Modifier.weight(1f), w = 6) }; Small(c.s("reason")); if (c["query"] == null) c.num("clock_at")?.let { Wait(it, c.num("clock_min")) }
            Ends { Tag(if (c["query"] != null) "Question sent" else if (c.n("short") > 0) "Paid less" else SAYS[c["stage"]] ?: "", if (c["stage"] == "rejected") Tone.Bad else if (group(c) == "done") Tone.Good else Tone.Plain); T(rupees(listOf("final_ok", "final_asked", "pre_ok", "asked").firstNotNullOfOrNull { c.num(it) } ?: 0), w = 6) } } } }
        if (roomy) Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { groups.forEach { Box(Modifier.weight(1f)) { column(it) } } } else groups.forEach { column(it) }
    } }
}
/** One claim as the company sees it: what was asked, the bill, the papers, and three possible answers. */
@Composable
private fun CompanyClaim(x: Row, company: String) {
    val app = LocalApp.current; val d = doer(); val p = x.row("patient")!!; val stage = x.s("stage"); val asked = x.num("final_asked") ?: x.n("asked"); var mode by remember(x.id, stage) { mutableStateOf("approve") }; var text by remember(x.id, stage) { mutableStateOf("") }
    var amount by remember(x.id, stage, asked) { mutableStateOf(typed(asked)) }; val paise = toPaise(amount) ?: 0; var view by remember { mutableStateOf<Row?>(null) }
    fun answer(name: String, done: String, vararg more: Pair<String, Any?>) = d.run(name, some("id" to x.id, *more), done) { text = ""; mode = "approve" }
    Page(p.s("name"), { app.go("company") }, kick = "Claim", sub = SAYS[stage]) { OnlySample(company); Columns({
        Card { T(x.s("reason"), w = 6); Muted("Policy ${x["policyNo"]}. Cover left ${rupees(x.n("sumLeft"))}. ${join(x["doctor"], x["room"]?.let { ROOM_NAME[it] }, age(p["dob"])?.let { "age $it" })}"); x.num("clock_at")?.let { Wait(it, x.num("clock_min")) }
            Wrap(24) { Figure("Asked for", rupees(asked)); Figure("Bill so far", rupees(x.n("total"))); x.num("pre_ok")?.let { Figure("First approval", rupees(it)) } } }
        if (x["query"] != null) Notice("Waiting for the hospital to answer: ${x["query"]}", Tone.Plain, "clock") else x["reply"]?.let { Card { T("The hospital replied", w = 6); T(it) } }
        if (group(x) == "you") Card {
            Pick("Your answer", listOf("approve" to "Approve", "ask" to "Ask a question", "reject" to "Refuse"), mode) { mode = it }
            if (mode == "approve") { Field("Approved amount", amount, { amount = it }, keys = Keys.Decimal, prefix = "₹"); if (paise < asked) Field("Why is it lower?", text, { text = it }, "The hospital and the family see this", max = 300) }
            else Field(if (mode == "ask") "Your question" else "Reason", text, { text = it }, if (mode == "reject") "The family sees this. Write it in plain words" else null, many = true, max = 300)
            Problem(d)
            when (mode) {
                "approve" -> Btn("Approve ${if (paise > 0) rupees(paise) else ""}".trim(), on = paise > 0 && (paise >= asked || text.isNotBlank()), busy = d.busy != null, full = true) { answer("insurer.approve", "Approved. The hospital and the family see it now", "amount" to paise, "note" to text.takeIf { paise < asked }) }
                "ask" -> Btn("Send question", on = text.isNotBlank(), busy = d.busy != null, full = true) { answer("insurer.ask", "Question sent", "text" to text) }
                else -> Sure("Refuse this claim", "Press again to refuse", Look.Danger, full = true, busy = d.busy != null, on = text.isNotBlank()) { answer("insurer.reject", "Refused. The family is told", "reason" to text) }
            }
        }
        if (stage == "final_ok") Btn("Go to Payments", icon = "wallet", full = true) { app.go("payouts") }
    }, {
        Section("Papers") { x.texts("wanted").distinct().forEach { k -> val name = PAPER[k] ?: k; val have = x.rows("docs").find { it["kind"] == k }?.id; Ends { T(name, w = 5); if (have != null) Btn("View", Look.Quiet, a11y = "View $name") { app.launch { try { view = app.call("insurer.paper", obj("claimId" to x.id, "id" to have)).row() } catch (e: ApiError) { d.error = e.message } } } else Tag("Not added") } } }
        Section("The bill") { x.rows("lines").forEach { l -> val n = l.n("qty"); Amount(if (l["category"] == "room") "${ROOM_NAME[l["label"]] ?: l["label"]}, ${plural(n, "day")}" else l.s("label") + if (n > 1) " × $n" else "", rupees(l.n("amount"))) } }
        Section("History") { ClaimLog(x.rows("log")) }
    }) }
    view?.let { v -> Sheet("Document", { view = null }) { val image = remember(v) { picture(v.s("data")) }; if (image != null) Image(image.asImageBitmap(), "Paper sent by the hospital", Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.Fit) else Notice("This paper could not be shown") } }
}
/** Approved claims, paid one by one or together with one reference. */
@Composable
fun Payouts() {
    val got = load("insurer.claims"); val d = doer(); var off by remember { mutableStateOf(emptySet<String>()) }; var tds by remember { mutableStateOf("10") }; var less by remember { mutableStateOf<Row?>(null) }
    val all = got.row?.rows("claims") ?: emptyList(); val due = all.filter { it["stage"] == "final_ok" }; val chosen = due.filter { it.id !in off }; val total = chosen.sumOf { it.n("final_ok") }
    fun after(p: Long) = p - Math.round(p * tds.toLong() / 10000.0) * 100
    Page("Payments", deep = true, big = got.row?.let { rupees(total) }, sub = got.row?.let { "${plural(due.size, "approved claim")} to pay to ${it["hospital"]}" }) { Show(got) { x -> OnlySample(x.s("company"))
        if (due.isEmpty()) Empty("Nothing to pay. Approved claims appear here", "wallet") else {
            Section("To pay") { Rows(due) { c -> val name = c.row("patient")!!.s("name"); Stack(8, Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { Across { Grow { T(name, w = 6); Small("${c["reason"]}. Policy ${c["policyNo"]}"); if (c.num("reminded") != null) Tag("The hospital sent a reminder", Tone.Warn, "clock") }; T(rupees(c.n("final_ok")), w = 6) }
                Wrap { Btn(if (c.id in off) "Left out. Add again" else "Leave out", Look.Quiet, a11y = if (c.id in off) "Pay with the others: $name" else "Leave out: $name") { off = if (c.id in off) off - c.id else off + c.id }; Btn("Pay less", Look.Quiet, a11y = "Pay less: $name") { d.error = null; less = c } } } } }
            Card { Pick("Tax taken at source (TDS)", listOf("10" to "10%", "2" to "2%", "0" to "None"), tds) { tds = it }; Amount("Reaches the hospital", rupees(after(total)), true); if (less == null) Problem(d)
                Sure("Pay ${plural(chosen.size, "claim")}${if (chosen.size > 1) " together" else ""}", "Yes, pay ${rupees(after(total))}", full = true, busy = d.busy != null, on = chosen.isNotEmpty()) { d.run("insurer.pay", obj("ids" to chosen.map { it.id }, "tds" to tds.toLong()), "Paid. The hospital’s claims are marked by themselves") }
                Small("One reference for the whole payment. The hospital’s claims are marked as paid by themselves.") }
        }
        val missing = all.filter { it.n("short") > 0 }; if (missing.isNotEmpty()) Section("Paid less than approved") { missing.forEach { c -> val name = c.row("patient")!!.s("name"); Stack(8) { T(name, w = 6); c.row("paid")?.get("note")?.let { Small(it) }; Btn("Pay the rest, ${rupees(c.n("short"))}", Look.Line, busy = d.busy != null, a11y = "Pay the rest: $name") { d.run("insurer.rest", obj("id" to c.id), "Paid. The claim is complete") } } } }
        val paid = all.filter { it["stage"] == "settled" && it.row("paid") != null && it.n("short") == 0L }.sortedByDescending { it.row("paid")!!.n("at") }; if (paid.isNotEmpty()) Section("Paid in the last 30 days") { Rows(paid) { c -> val m = c.row("paid")!!; Item { Grow { T(c.row("patient")!!.s("name"), w = 5); Small("${dayTime(m.n("at"))}. ${m.s("note")}") }; T(rupees(m.num("amount") ?: c.n("final_ok"))) } } }
    } }
    less?.let { c -> Sheet("Pay less, ${c.row("patient")!!["name"]}", { less = null }) { var amount by typing(); var why by typing(); val paise = toPaise(amount) ?: 0
        Muted("Approved: ${rupees(c.n("final_ok"))}. The hospital sees what is missing and why."); Field("Amount you allow", amount, { amount = it }, keys = Keys.Decimal, prefix = "₹"); Field("Why is it lower?", why, { why = it }, max = 300)
        Send(d, if (paise > 0) "Pay ${rupees(after(paise))}" else "Pay", paise > 0 && paise < c.n("final_ok") && why.isNotBlank()) { d.run("insurer.pay", obj("ids" to listOf(c.id), "tds" to tds.toLong(), "less" to obj("amount" to paise, "note" to why)), "Paid. The hospital sees what is missing") { less = null } } } }
}
