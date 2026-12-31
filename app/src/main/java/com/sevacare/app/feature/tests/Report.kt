package com.sevacare.app.feature.tests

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

/** How far one test is on the patient's phone, how to prepare, and the report once a doctor has signed it. */
@Composable
fun TestCard(x: Row, fresh: Boolean = false) { val app = LocalApp.current; var open by remember { mutableStateOf(false) }; val ready = x["status"] == "done"; val outside = x.yes("outside"); val stage = x.n("stage").toInt(); val scan = x["kind"] == "scan"; val bad = x.yes("flagged") || x.yes("critical"); val found = if (scan) "scanTag" else "outsideTag"
    val steps = listOf("s_ordered", if (scan) "s_scan" else "s_sample", "s_check", "s_ready")
    Panel { Across(top = true) { Tile(if (scan) "scan" else "lab", ready); Grow { T(x.s("name"), w = 6); Small(if (outside) app.t("doneOutside") else if (ready) dayTime(x.n("at")) else app.t(steps[stage.coerceIn(0, 3)])) } }
        if (ready && !outside) Tag(app.t(if (bad) found else "s_ready"), if (x.yes("critical")) Tone.Bad else if (bad) Tone.Warn else Tone.Good, if (bad) "alert" else "check")
        if (!ready && !outside) Row(Modifier.fillMaxWidth().semantics(true) {}, Arrangement.spacedBy(4.dp)) { steps.forEachIndexed { i, s -> val now = i == stage; Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Box(Modifier.fillMaxWidth().height(8.dp).background(if (i < stage) C.brand else if (now) C.sun else C.hair, CARD).then(if (now) Modifier.border(1.dp, C.brand, CARD) else Modifier)); T(app.t(s), size = S.small * .92f, w = if (now) 6 else 4, color = if (now) C.ink else if (i < stage) C.ink2 else C.ink3) } } }
        x.num("planAt")?.let { Notice(app.t("goAt", "x" to dayTime(it), "y" to x.s("planPlace")), Tone.Good, "clock") }; x["again"]?.let { Notice(app.t("sampleRetake", "x" to it), Tone.Warn) }
        if (x["prep"] != null && x["prep"] != "none") T(app.t("p_${x["prep"]}")); if (x.yes("askPregnant")) Small(app.t("tellPregnant"))
        if (ready && !outside) { x["plain"]?.let { T(it) }; Btn(app.t("openReport"), if (fresh) Look.Line else Look.Plain, "file", a11y = "${app.t("openReport")}, ${x["name"]}") { open = true } }
    }
    if (open) ReportSheet(x.id, x.s("name")) { open = false }
}
@Composable fun ReportSheet(id: String, name: String, close: () -> Unit) = Sheet(name, close, wide = true) { Report(id, close) }

/** One report, the same page for the patient, the family and the staff. Doctors also find their buttons here. */
@Composable
fun Report(id: String, done: () -> Unit) = Show(load("report.get", obj("id" to id))) { r ->
    val app = LocalApp.current; val d = doer(); var job by remember { mutableStateOf<String?>(null) }; val staff = app.hat?.isStaff == true; val scan = r["kind"] == "scan"; val found = if (scan) "scanTag" else "outsideTag"; val p = r.row("patient")!!; val rep = r.row("report"); val at = r.row("at")!!; val vals = r.rows("vals"); val out = vals.count { it["flag"] != null }; val pics = r.rows("pictures"); val signs = r.yes("canSign"); var comment by typing(); var plain by typing(); var reason by typing()
    when {
        job == "print" -> { Show(load("report.page", obj("id" to id))) { Printer(it.s("title"), it.s("html")) }; Btn("Back to the report", Look.Quiet, "back") { job = null }; return@Show }
        job == "correct" && !scan -> { EnterValues(id, true) { job = null }; return@Show }
        job == "correct" -> { ScanForm("Send the corrected report", d, r, true) { x, why -> d.run("report.correct", obj("id" to id, "reason" to why, "scan" to x), "Corrected. The doctor and the patient have been told") { job = null } }; return@Show }
    }
    Stack(20) {
        Stack(10) {
            Wrap { if (r.yes("urgent")) Tag(app.t("urgent"), Tone.Bad, "alert"); if (r.yes("critical")) Tag(if (staff) "Dangerous" else app.t(found), Tone.Bad, "alert") else if (r.yes("flagged")) Tag(app.t(found), Tone.Warn, "alert") else if (r.yes("ready")) Tag(app.t("s_ready"), Tone.Good, "check"); if (!r.yes("ready")) Tag(app.t(when (r["status"]) { "check" -> "s_check"; "taken" -> if (scan) "s_scan" else "s_sample"; else -> "s_ordered" }), icon = "clock") }
            Muted(join(p["name"], age(p["dob"])?.let { "$it years" }, p["sex"], p["uhid"])); if (staff) r["reason"]?.let { T("Asked by ${r.row("orderedBy")?.get("name")}: $it") }
            r["back"]?.let { Notice("Sent back: $it", Tone.Warn) }; at.num("corrected")?.let { c -> Notice(join(app.t("corrected", "x" to dayTime(c)), r.rows("versions").lastOrNull()?.get("reason")), Tone.Warn) }; if (!staff && r.yes("critical")) Notice(app.t("dangerNote"))
        }
        r["plain"]?.let { Panel(C.sun) { Small(app.t("whatItMeans"), color = C.brand, w = 6); T(it, size = S.lead, w = 5, color = C.brand) } }
        val seen = @Composable { rep?.get("conclusion")?.let { Section(app.t("conclusion")) { T(it, size = S.lead, w = 5) } }; if (pics.isNotEmpty()) Section(app.t("pictures")) { Pictures(pics, r.s("name")) }; rep?.get("findings")?.let { Section(app.t("findings")) { T(it) } }
            if (staff) { rep?.get("note")?.let { Notice("From ${r.row("enteredBy")?.get("name")}: $it", Tone.Plain, "lab") }; r.row("safety")?.let { Small("Safety questions before the scan: ${asked(it)}") } } }
        val sign = @Composable { Section("Your signature") {
            if (job == "back") { Field("What has to be done again?", reason, { reason = it }, max = 300); Problem(d); Wrap { Btn("Send back", Look.Danger, on = reason.isNotBlank(), busy = d.busy != null) { d.run("report.back", obj("id" to id, "reason" to reason), "Sent back") { done() } }; Btn("Do not send back", Look.Quiet) { job = null } } }
            else { if (scan) ScanForm("Sign the report", d, r) { x, _ -> d.run("report.sign", obj("id" to id, "scan" to x), "Signed. The doctor and the patient can see it") { done() } }
                else { Field("Comment (optional)", comment, { comment = it }, many = true, max = 500); Field("What it means, in plain words (optional)", plain, { plain = it }, "The patient reads this first", many = true, max = 500); Send(d, "Sign the report") { d.run("report.sign", some("id" to id, "comment" to comment.ifBlank { null }, "plain" to plain.ifBlank { null }), "Signed. The doctor and the patient can see it") { done() } } }
                Btn("Send back to ${if (scan) "the scan room" else "the lab"}", Look.Quiet) { job = "back" } } } }
        // A radiologist writes beside the pictures where there is room.
        if (scan && signs) Columns({ seen() }, { sign() }) else {
            if (scan) seen()
            if (vals.isNotEmpty()) Stack(12) { T(if (out > 0) app.t("someOutside", "x" to out, "y" to vals.size) else app.t("allUsual"), w = 6); if (out > 0 && !r.yes("critical") && !staff) Muted(app.t("outsideNote")); if (r.yes("child")) Notice(app.t("adultRange"), Tone.Plain, "family"); Values(vals) } else if (!scan) r["result"]?.let { T(it) }
            if (vals.isNotEmpty()) rep?.get("comment")?.let { T(it) }
            if (signs) sign() }
        if (r.yes("canSee")) Btn("I have read it", Look.Line, "check", busy = d.busy == "report.seen", full = true) { d.run("report.seen", obj("id" to id), "Marked as read") { done() } }; if (staff) r.row("seenBy")?.let { Small("Read by ${it["name"]}, ${dayTime(r.n("seenAt"))}", color = C.good, w = 5) }
        r.rows("versions").takeIf { it.isNotEmpty() }?.let { old -> Section(app.t("before")) { old.forEach { v -> Panel { Small(dayTime(v.n("at"))); T(v.s("result")) } } } }
        if (r.yes("ready") && r["result"] != null) Stack(10) { Small((r.row("signedBy")?.let { app.t("signedBy", "x" to join(it["name"], it["title"])) } ?: app.t("notSigned")) + "\n" + dayTime(at.n("done"))); Wrap { Btn(app.t("printReport"), Look.Plain, "print") { job = "print" }; if (r.yes("canCorrect")) Btn("Correct it", Look.Quiet, "edit") { job = "correct" } } }
        if (job == null && !signs) Problem(d)
    }
}
private fun asked(s: Row) = s.row("answers")?.json?.keys?.joinToString(", ") { k -> "${mapOf("pregnant" to "pregnancy", "form_f" to "pregnancy and Form F", "contrast" to "dye", "metal" to "metal in the body")[k] ?: k}: ${s.row("answers")!![k]}" }?.ifEmpty { null } ?: "none needed"
