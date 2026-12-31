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
import com.sevacare.app.ui.*
import androidx.compose.ui.platform.LocalContext
import com.sevacare.app.feature.billing.ClaimLog

/** One claim: the next step first, then its papers and history. */
@Composable
fun Claim(x: Row, hospital: String) {
    val app = LocalApp.current; val d = doer(); val visit = x.row("visit")!!; val bed = visit.row("bed"); val stage = x.s("stage"); var text by remember(x.id) { mutableStateOf("") }; var mode by remember(x.id) { mutableStateOf("approve") }
    // 1 for the first request, 2 for the final bill, 0 when nothing is to be sent.
    val send = when (stage) { "to_send" -> 1; "final_to_send" -> 2; else -> 0 }; val asked = x.num("final_asked") ?: x.num("asked") ?: 0
    // Suggests an amount whenever the claim moves on. Typing over it is kept until then.
    var amount by remember(x.id, stage) { mutableStateOf(typed(if (send == 1) maxOf(x.n("expected"), 50_000_00) else if (send == 2) x.n("expected") else if (stage == "pre_ok") maxOf(x.n("expected"), x.n("pre_ok")) else if (stage == "final_ok") x.n("final_ok") else asked)) }; val paise = toPaise(amount) ?: 0
    val away = stage in listOf("pre_sent", "final_sent") && x["query"] == null; val connected = x["connected"] != null; val short = x["short_state"] == "open"
    // A connected company answers and pays by itself, so the forms for typing it in stay folded.
    var hand by remember(x.id, stage) { mutableStateOf(false) }; val byHand = !connected || hand; var more by remember(x.id, stage) { mutableStateOf(false) }; var tds by remember(x.id, stage) { mutableStateOf("") }; var why by remember(x.id, stage) { mutableStateOf("") }
    val hours = if (send == 1) "one" else "three"; val late = x.num("clock_at")?.let { since(it) > x.n("clock_min") } == true
    fun run(name: String, done: String, vararg more: Pair<String, Any?>) = d.run(name, obj("id" to x.id, *more), done) { text = "" }
    Page(visit.row("patient")?.s("name"), { app.go("claims") }, kick = "Claim", sub = x.s("insurer")) { Columns({
        Card { T(x.s("insurer") + (x["tpa"]?.let { ", through $it" } ?: ""), w = 6); Muted("Policy ${x["policyNo"]}. Cover left ${rupees(x.n("sumLeft"))}. ${join(visit["reason"], bed?.get("number"))}"); x.num("clock_at")?.let { Wait(it, x.num("clock_min")) }
        Wrap(24) { Figure("Bill so far", rupees(x.n("total"))); Figure("Policy should pay", rupees(x.n("expected"))) } }
        x["query"]?.let { q -> Card { T("The insurer asks", w = 6); T(q); Field("Reply", text, { text = it }, many = true); Btn(if (connected) "Send reply" else "Mark as replied", on = text.isNotBlank(), busy = d.busy != null, full = true) { run("claim.reply", if (connected) "Reply sent" else "Reply recorded", "text" to text) } } }
        if (send > 0) Card { T(if (send == 1) "Send first request" else "Send final bill", w = 6); Muted(if (connected) "It goes to the company’s own screen with the papers. The answer comes back here by itself. The $hours-hour clock starts and the family sees it." else "Send the papers on the insurer’s portal, then record it here. The $hours-hour clock starts and the family sees it."); Field("Amount asked for", amount, { amount = it }, keys = Keys.Decimal, prefix = "₹"); Btn(if (connected) "Send claim" else "Sent to insurer", on = paise > 0, busy = d.busy != null, full = true) { run("claim.send", if (connected) "Sent. The clock has started" else "Clock started", "amount" to paise) } }
        if (away && late) Notice("The insurer is past its time limit. Call them, and note the time." + if (stage == "final_sent") " The bill is closed, so the wait adds nothing to it. Any extra cost of a late final answer is the insurer’s to pay." else "", Tone.Warn, "clock")
        if (connected && (away || stage == "final_ok" || short)) Card { T(if (away) "Waiting for the company’s answer" else "Waiting for the company’s payment", w = 6); Muted("It appears here by itself."); Btn(if (hand) "Hide the form" else "Record it by hand", Look.Quiet) { hand = !hand } }
        if (away && byHand) Card {
            Pick("What did the insurer say?", listOf("approve" to "Approved", "query" to "Asked a question", "reject" to "Refused"), mode) { mode = it }
            if (mode == "approve") Field("Approved amount", amount, { amount = it }, "Asked for ${rupees(asked)}", Keys.Decimal, prefix = "₹")
            Field(when (mode) { "approve" -> "Approval number"; "query" -> "Their question"; else -> "Reason given" }, text, { text = it })
            Btn(when (mode) { "approve" -> "Record approval"; "query" -> "Record question"; else -> "Record refusal" }, if (mode == "reject") Look.Danger else Look.Main, on = text.isNotBlank() && (mode != "approve" || paise > 0), busy = d.busy != null, full = true) {
                when (mode) { "approve" -> run("claim.approve", "Approval recorded", "amount" to paise, "reference" to text); "query" -> run("claim.query", "Question recorded", "text" to text); else -> run("claim.reject", "Refusal recorded", "reason" to text) }
            }
        }
        if (stage == "pre_ok") Card { T("Approved: ${rupees(x.n("pre_ok"))}", w = 6); if (x.n("expected") > x.n("pre_ok")) Notice("The bill has passed the first approval. Ask for more before the patient goes home.", Tone.Warn)
            if (more) { Field("New total", amount, { amount = it }, keys = Keys.Decimal, prefix = "₹"); Field("Why it costs more", text, { text = it }, max = 300); Btn("Ask for more", on = paise > x.n("pre_ok") && text.isNotBlank(), busy = d.busy != null, full = true) { run("claim.more", "Asked for more", "amount" to paise, "reason" to text) } } else Btn("Treatment costs more", Look.Line) { more = true } }
        val remind = @Composable { Btn("Remind the insurer", Look.Line, "clock", d.busy == "claim.remind") { d.run("claim.remind", obj("id" to x.id), "Reminder kept in the history") } }
        if (stage == "final_ok") { if (byHand) Card { val tax = if (tds.isEmpty()) 0 else toPaise(tds) ?: 0; val gap = x.n("final_ok") - paise - tax
            T("Money from the insurer", w = 6); Muted("Approved: ${rupees(x.n("final_ok"))}"); Field("Reached the bank", amount, { amount = it }, keys = Keys.Decimal, prefix = "₹"); Field("Tax taken at source (TDS), optional", tds, { tds = it }, "Often 10%. Your accountant claims it back", Keys.Decimal, prefix = "₹")
            if (gap > 0) { Notice("${rupees(gap)} is missing", Tone.Warn); Field("Why did they pay less?", why, { why = it }, max = 300) }; Field("Bank reference", text, { text = it })
            Btn("Record payment", on = text.isNotBlank() && paise > 0 && gap >= 0 && (gap == 0L || why.isNotBlank()), busy = d.busy == "claim.settle", full = true) { run("claim.settle", "Payment recorded", "reference" to text, "received" to paise, "tds" to tax, "note" to why) } }; remind() }
        if (short) Card { T("${rupees(x.n("short"))} is still missing", w = 6); Muted("The insurer paid less than it approved. Ask for the rest. The family does not pay this.")
            if (byHand) { Field("Bank reference, or why you give it up", text, { text = it }, max = 300); Wrap { Btn("The rest was paid", on = text.isNotBlank(), busy = d.busy == "claim.short") { run("claim.short", "Claim complete", "end" to "paid", "note" to text) }; Sure("Give it up", "Yes, give up ${rupees(x.n("short"))}", Look.Plain, on = text.isNotBlank()) { run("claim.short", "Closed", "end" to "left", "note" to text) } } }; remind() }
        Problem(d)
    }, { ClaimPapers(x, hospital); Section("History") { ClaimLog(x.rows("log")) } }) }
}
/** What is still missing, one press to ask the family, and the details ready to paste into the insurer's own site. */
@Composable
private fun ClaimPapers(x: Row, hospital: String) {
    val app = LocalApp.current; val context = LocalContext.current; val d = doer(); var open by remember { mutableStateOf(false) }; var picked by remember { mutableStateOf(emptyList<String>()) }; var text by typing()
    val visit = x.row("visit")!!; val p = visit.row("patient")!!; val missing = x.texts("missing"); val live = x["stage"] !in listOf("settled", "rejected")
    fun details() { val bed = visit.row("bed"); copy(context, listOfNotNull("Hospital: $hospital", "Patient: ${p["name"]}", "Hospital number: ${p["uhid"]}", p["dob"]?.let { "Date of birth: $it" }, p["sex"]?.let { "Sex: $it" }, "Policy number: ${x["policyNo"]}", x["tpa"]?.let { "TPA: $it" }, "Reason for admission: ${visit["reason"]}", "Doctor: ${visit["doctor"]}", bed?.let { "Room: ${join(it["ward"], it["number"], it.num("rate")?.let(::rupees))}" }, "Admitted on: ${visit["date"]}", "Bill so far: ${rupees(x.n("total"))}", "Expected from policy: ${rupees(x.n("expected"))}").joinToString("\n")); app.say("Copied. Paste it into the insurer’s form") }
    Section("Papers") {
        if (missing.isNotEmpty()) Notice("Still missing: ${paperList(missing)}", Tone.Warn) else Notice("Every paper this insurer asks for is here", Tone.Good, "check")
        x["ask"]?.let { Muted("Asked the family: $it") }; Papers(p.id, (x.texts("wanted") + "old_report" + x.rows("docs").map { it.s("kind") }).distinct())
        Wrap { if (live) Btn("Ask the family", if (missing.isNotEmpty() && x["ask"] == null) Look.Main else Look.Plain, "family") { picked = missing; text = x.s("query"); d.error = null; open = true }; Btn("Copy details", Look.Plain, "file") { details() }; x["portal"]?.let { Btn("Open insurer’s site", Look.Plain, "globe") { browse(context, it) } } }
        x["insurerPhone"]?.let { Btn("Call the insurer’s helpline, $it", Look.Quiet, "phone") { dial(context, it) } }
    }
    if (open) Sheet("Ask the family", { open = false }) { Muted("They see this on their phone, with a button to add each paper."); Checks("Papers", PAPER_OPTIONS, picked) { picked = it }; Field("Message (optional)", text, { text = it }, "Write it in plain words", many = true, max = 300); Send(d, "Send to the family", picked.isNotEmpty() || text.isNotBlank()) { d.run("claim.ask", obj("id" to x.id, "text" to text, "kinds" to picked), "Sent to the family") { open = false } } }
}
