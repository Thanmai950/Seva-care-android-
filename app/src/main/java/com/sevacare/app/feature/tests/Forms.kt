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
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.sevacare.app.feature.insurance.photos

val FLAG = mapOf("" to "Usual", "L" to "Low", "H" to "High", "LL" to "Very low", "HH" to "Very high", "A" to "Not usual")
private fun choices(m: Row): List<Option>? { val u = m["usual"] ?: return null; return when { u.equals("Negative", true) -> (if (m.s("key").startsWith("u")) listOf("Negative", "Trace", "1+", "2+", "3+") else listOf("Negative", "Positive")).map { it to it }; u.equals("Not seen", true) -> listOf("Not seen", "Seen").map { it to it }; else -> null } }

/** The lab types what the machine shows. High and low are marked while typing. */
@Composable
fun EnterValues(id: String, correct: Boolean = false, done: () -> Unit) = Show(load("report.get", obj("id" to id))) { r ->
    val app = LocalApp.current; val d = doer(); val form = r.row("form")!!; val list = form.rows("measures"); val sex = r.row("patient")?.get("sex")
    val values = remember(id) { mutableStateMapOf<String, String>().apply { r.rows("vals").forEach { put(it.s("key"), it.s("value")) } } }; var text by typing(if (r.rows("vals").isEmpty()) r.s("result") else ""); var comment by typing(r.row("report")?.s("comment") ?: ""); var plain by typing(r.s("plain")); var reason by typing(); var flagged by remember { mutableStateOf(false) }; var danger by remember { mutableStateOf<List<String>?>(null) }
    @Composable fun one(m: Row) { val key = m.s("key"); val c = choices(m); val now = values[key] ?: ""
        if (c != null) Pick(m.s("name"), c, now) { values[key] = it; danger = null }
        else { val f = judge(m, now, sex); val (low, high) = rangeFor(m, sex); Column { Field(join(m["name"], m["unit"]), now, { values[key] = it; danger = null }, rangeText(low, high, m["usual"]).takeIf { it.isNotEmpty() }?.let { "Usual: $it" }, if (m["usual"] != null) Keys.Text else Keys.Decimal, max = 20); if (f.isNotEmpty()) Tag(FLAG[f] ?: "", flagTone(f), "alert") } } }
    Stack {
        Muted(join(r.row("patient")?.get("name"), r["sampleNo"], r["reason"])); r["back"]?.let { Notice("Sent back: $it", Tone.Warn) }
        if (list.isEmpty()) { Field("Result", text, { text = it }, "Numbers with units and the usual range", many = true); Toggle("Outside the usual range", flagged, "Alerts the doctor right away") { flagged = it } }
        else { val n = if (LocalRoom.current >= 620.dp) 2 else 1; list.chunked(n).forEach { line -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { line.forEach { Box(Modifier.weight(1f)) { one(it) } }; repeat(n - line.size) { Spacer(Modifier.weight(1f)) } } }
            if (!form.yes("confirmed")) Small("These ranges are starting values for adults. The lab has not confirmed them yet: open Test ranges.") }
        Field("Note for the doctor (optional)", comment, { comment = it }, many = true); Field("What it means, in plain words (optional)", plain, { plain = it }, "The patient reads this first", many = true)
        if (correct) Field("Why is it corrected?", reason, { reason = it }, "The patient and the doctor see this")
        danger?.let { Notice("Check again: ${it.joinToString(", ")}. This is a dangerous value. The doctor is told at once when you send it") }
        val given = values.filter { it.value.isNotBlank() }; val any = text.isNotBlank() || given.isNotEmpty() || (correct && comment.isNotBlank())
        Send(d, if (danger != null) "It is correct, send it now" else if (correct) "Send the corrected report" else "Send report", any && (!correct || reason.isNotBlank()), if (danger != null) Look.Danger else Look.Main) {
            val sent = given.map { (k, v) -> obj("key" to k, "value" to v) }; val note = comment.ifBlank { null }
            if (correct) { val bad = list.filter { judge(it, values[it.s("key")] ?: "", sex).length == 2 }
                if (bad.isNotEmpty() && danger == null) danger = bad.map { "${it["name"]} ${values[it.s("key")]} ${it.s("unit")}" }
                else d.run("report.correct", some("id" to id, "reason" to reason, "values" to sent.ifEmpty { null }, "comment" to if (sent.isEmpty()) comment.ifBlank { text } else note, "plain" to plain.ifBlank { null }), "Corrected. The doctor and the patient have been told") { done() }
            } else d.run("test.enter", some("id" to id, "values" to sent, "comment" to note, "plain" to plain.ifBlank { null }, "text" to text.takeIf { sent.isEmpty() }, "flagged" to flagged.takeIf { sent.isEmpty() }, "sure" to (danger != null))) { val o = it.row(); val bad = o?.texts("danger") ?: emptyList(); if (bad.isNotEmpty()) danger = bad else { app.say(if (o?.get("status") == "check") "Sent to the doctor who signs" else "Sent to the doctor and the patient"); done() } }
        }
    }
}
/** The sample cannot be used. The ward is asked for a new one, and the patient knows why. */
@Composable
fun Refuse(id: String, done: () -> Unit) { val d = doer(); var why by typing(); var own by typing(); val reason = own.trim().ifEmpty { why }
    Pick("What is wrong with it?", listOf("Not enough blood", "Clotted", "Wrong tube", "No label", "Too old").map { it to it }, why) { why = it }; Field("Or write it", own, { own = it }, max = 200)
    Send(d, "Ask for a new sample", reason.isNotEmpty(), Look.Danger) { d.run("test.reject", obj("id" to id, "reason" to reason), "A new sample has been asked for") { done() } }
}
/** When and where, so the patient can wait in bed or at home and not in a corridor. */
@Composable
fun PlanScan(o: Row, done: () -> Unit) { val d = doer(); val first = remember { java.time.Instant.ofEpochMilli(o.num("plan_at") ?: ((System.currentTimeMillis() + 30 * 60_000) / 900_000 + 1) * 900_000).atZone(java.time.ZoneId.of("Asia/Kolkata")) }
    var day by typing(first.toLocalDate().toString()); var time by typing(first.toLocalTime().toString().take(5)); val bed = o.row("bed"); var bring by remember { mutableStateOf(true) }
    var place by typing(o["plan_place"] ?: mapOf("usg" to "Ultrasound room", "ct" to "CT room", "mri" to "MRI room", "ecg" to "ECG room")[o.row("form")?.get("machine")] ?: "X-ray room")
    DateField("Day", day, { day = it }, min = today()); TimeField("Time", time, { time = it }); Field("Room", place, { place = it }, max = 80); if (bed != null) Toggle("Bring the patient", bring, "Ward support brings them from ${bed["number"]} in time") { bring = it }
    Send(d, "Save the time", place.isNotBlank()) { d.run("scan.plan", obj("id" to o.id, "at" to java.time.OffsetDateTime.parse("${day}T$time:00+05:30").toInstant().toEpochMilli(), "place" to place, "bring" to (bed != null && bring)), "Saved. The patient can see it") { done() } }
}
/** Questions that must be answered at the machine, before anything starts. */
@Composable
fun Safety(o: Row, done: () -> Unit) { val d = doer(); val p = o.row("patient")!!; val answers = remember { mutableStateMapOf<String, String>() }; var agreed by remember { mutableStateOf(emptySet<String>()) }; val list = o.rows("questions")
    Muted("Ask ${p["name"]}, ${join(o["years"]?.let { "$it years" }, p["uhid"])}. Check the name and the number on the wristband or the card."); p.texts("allergies").takeIf { it.isNotEmpty() }?.let { Notice("Allergic to ${it.joinToString(", ")}") }
    list.forEach { q -> val k = q.s("key"); Panel { Pick(q.s("text"), listOf("no" to "No", "yes" to "Yes"), answers[k]) { answers[k] = it }; if (answers[k] == "yes") Toggle(q.s("then"), k in agreed) { agreed = if (it) agreed + k else agreed - k } } }
    Send(d, "Start", list.all { val k = it.s("key"); answers[k] == "no" || (answers[k] == "yes" && k in agreed) }) { d.run("scan.start", obj("id" to o.id, "answers" to answers.toMap(), "agreed" to agreed), "Started") { done() } }
}
/** What a scan shows, in the words of the doctor and in the words of the patient. */
@Composable
fun ScanForm(label: String, d: Doer, from: Row? = null, ask: Boolean = false, send: (report: Row, reason: String) -> Unit) {
    val old = from?.row("report"); var findings by typing(old?.s("findings") ?: ""); var conclusion by typing(old?.s("conclusion") ?: ""); var plain by typing(from?.s("plain") ?: ""); var flagged by remember { mutableStateOf(from?.yes("flagged") == true) }; var critical by remember { mutableStateOf(from?.yes("critical") == true) }; var reason by typing()
    Stack { Field("What the scan shows", findings, { findings = it }, many = true); Field("Conclusion", conclusion, { conclusion = it }, "The doctor reads this first", many = true, max = 1000); Field("What it means, in plain words (optional)", plain, { plain = it }, "The patient reads this first", many = true, max = 500)
        Toggle("Not normal", flagged, "The doctor is told") { flagged = it }; Toggle("Dangerous, needs action now", critical, "The doctor is told at once") { critical = it }; if (ask) Field("Why is it corrected?", reason, { reason = it }, "The patient and the doctor see this")
        Send(d, label, findings.isNotBlank() && conclusion.isNotBlank() && (!ask || reason.isNotBlank())) { send(Row(some("findings" to findings, "conclusion" to conclusion, "plain" to plain.ifBlank { null }, "flagged" to (flagged || critical), "critical" to critical)), reason) } }
}
/** After the scan: add the pictures and send them on. */
@Composable
fun ScanWork(id: String, checked: Boolean, done: () -> Unit) = Show(load("report.get", obj("id" to id))) { r ->
    val app = LocalApp.current; val context = LocalContext.current; val d = doer(); var note by typing(); var say by typing(); var critical by remember { mutableStateOf(false) }; var adding by remember { mutableStateOf(false) }; val list = r.rows("pictures")
    fun add(uris: List<Uri>) { val uri = uris.firstOrNull() ?: run { adding = false; note = ""; return }; adding = true
        app.launch { val data = shrink(context, uri, 2400, 86); if (data == null) { d.error = "This file could not be read as a picture. Choose another one"; adding = false } else { d.run("picture.add", some("orderId" to id, "mime" to "image/jpeg", "data" to data, "note" to note.ifBlank { null }), "Picture added") { add(uris.drop(1)) } } } }
    LaunchedEffect(d.error) { if (d.error != null) adding = false }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { if (it.isNotEmpty()) add(it) }; val camera = photos({ d.error = it }) { add(listOf(it)) }
    Stack { Muted(join(r.row("patient")?.get("name"), r.row("patient")?.get("uhid"), r["reason"])); r["back"]?.let { Notice("Sent back: $it", Tone.Warn) }
        Field("Name for the next picture (optional)", note, { note = it }, "For example: front view, side view", max = 80)
        Wrap { Btn("Add pictures", Look.Plain, "file", busy = adding) { many.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }; Btn("Take a photo", Look.Plain, "camera", on = !adding) { camera.take() }; Small("${list.size} of 12. JPG, PNG or WebP") }
        if (list.isNotEmpty()) Pictures(list, r.s("name")) { d.run("picture.remove", obj("id" to it), "Removed") }
        if (checked) { Field("Note for the radiologist (optional)", say, { say = it }, many = true, max = 500); Toggle("Looks dangerous", critical, "The doctor is told at once, before the report is written") { critical = it }; Problem(d); Btn("Send to radiologist", busy = d.busy == "scan.send", on = list.isNotEmpty() && !adding, full = true) { d.run("scan.send", some("id" to id, "note" to say.ifBlank { null }, "critical" to critical), "Sent to the radiologist") { done() } } }
        else ScanForm("Send report", d) { report, _ -> d.run("scan.send", obj("id" to id, "report" to report), "Sent to the doctor and the patient") { done() } }
    }
}
