package com.sevacare.app.feature.clinical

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
import com.sevacare.app.feature.tests.ReportSheet
import com.sevacare.app.feature.life.Life
import com.sevacare.app.feature.billing.AddCharge
import com.sevacare.app.feature.blood.*
import com.sevacare.app.feature.insurance.Papers
import com.sevacare.app.feature.theatre.BookTheatre
import java.util.Locale

private val SHEET = mapOf("vitals" to "Readings", "note" to "Note", "medicine" to "Add a medicine", "test" to "Order a test", "fit" to "Fit to go home", "leave" to "Patient is leaving", "theatre" to "Book an operation", "blood" to "Ask for blood", "allergy" to "Allergies", "finish" to "Finish visit", "charge" to "Care given")

/** One patient's chart. Doctors and nurses see the same page with their own buttons. */
@Composable
fun Chart(visitId: String, back: (() -> Unit)?) {
    val app = LocalApp.current; val got = load("chart", obj("visitId" to visitId)); val d = doer(); var open by remember { mutableStateOf<String?>(null) }; var whole by remember { mutableStateOf(false) }
    if (whole) got.row?.row("visit")?.row("patient")?.let { p -> androidx.activity.compose.BackHandler { whole = false }; return Page(p.s("name"), { whole = false }, true, kick = "Health since birth") { Life(p.id) } }
    val x = got.row ?: return Page("Patient", back) { Loading(got.error) }
    val v = x.row("visit")!!; val p = v.row("patient")!!; val doc = app.role == "doctor"; val live = !v.yes("ended"); val active = live && !v.yes("locked"); val opd = v["kind"] == "opd"; val status = v.s("status"); val bed = v.row("bed"); val allergies = p.texts("allergies")
    val sent = app.waiting.filter { it.failed == null }.map { it to Row(it.input) }; val unsent = sent.filter { it.second["visitId"] == visitId }; val on = mapOf("visitId" to visitId).toList().toTypedArray()
    fun start(o: String) { d.error = null; open = o }; val close = { open = null }
    Page(p.s("name"), back, kick = if (bed != null) "${bed["ward"]}, ${bed["number"]}" else "Token ${v["token"]}", sub = join(age(p["dob"])?.let { "$it years" }, p["sex"], p["uhid"], x["blood"])) {
        Card {
            T(v.s("reason"), w = 5)
            if (allergies.isNotEmpty()) Notice("Allergic to ${allergies.joinToString(", ")}") else Small("No known allergies recorded")
            if (live) Btn(if (doc) "Correct allergies or blood group" else "Correct allergies", Look.Quiet, "edit") { start("allergy") }
        }
        if (x.yes("unknown")) Notice("Admitted in an emergency without a name. Allergies and past illnesses are not known", Tone.Warn)
        if (app.offlineSince != null && live) Notice("Others may have changed this since. Check with the ward before you give a medicine", Tone.Warn, "offline")
        if (live) Wrap {
            if (doc) {
                if (opd && status == "arrived") Btn("Call in", busy = d.busy == "opd.call") { d.run("opd.call", obj(*on)) }
                if (active) { Btn("Medicine", if (status == "arrived") Look.Plain else Look.Main, "pill") { start("medicine") }; Btn("Test", Look.Plain, "lab") { start("test") } }
                if (!opd && status == "admitted" && app.has("theatre")) Btn("Operation", Look.Plain, "theatre") { start("theatre") }
                if (active && app.has("blood") && (!opd || status == "with_doctor")) Btn("Blood", Look.Plain, "blood") { start("blood") }
            }
            Btn("Note", Look.Plain, "file") { start("note") }; Btn("Readings", if (doc) Look.Plain else Look.Main, "pain") { start("vitals") }
            if (doc) { if (opd && status == "with_doctor") Btn("Finish visit", Look.Line, "check") { start("finish") }; if (!opd && status == "admitted") Btn("Fit to go home", Look.Line, "door") { start("fit") } }
            else {
                if (active) Btn("Care given", Look.Plain, "plus") { start("charge") }
                if (status == "leaving" && x.rows("steps").any { it["key"] == "handover" && it["status"] == "active" }) Btn("Home-care papers given", Look.Line, "check", d.busy == "visit.handover") { d.run("visit.handover", obj(*on), "Marked as given") }
                if (status == "cleared") Btn("Patient is leaving", Look.Line, "door") { start("leave") }
            }
        }
        if (if (opd) status in listOf("after_doctor", "ended") else status !in listOf("admitted", "arrived")) PaperButton(visitId, "doctor", if (opd) "Prescription" else "Discharge summary")
        if (unsent.isNotEmpty()) Notice(Tone.Warn, "clock") { T("Not sent yet", w = 5); unsent.forEach { (w, i) -> T("${clockTime(w.at)}: ${i["text"] ?: readingsLine(i)}") } }
        if (open == null) Problem(d)
        Columns({
            LatestReadings(x.rows("vitals")); if (!opd) Doses(x, sent.map { it.second["id"] }, doc, d)
            Section("Medicines and tests") { val list = x.rows("orders"); if (list.isEmpty()) Muted("Nothing ordered yet"); Rows(list) { o -> OrderRow(o, doc && active, d) } }
        }, {
            Section("Where this visit is") { JourneyLine(x.rows("steps")) }
            x.rows("notes").takeIf { it.isNotEmpty() }?.let { Section("Notes") { it.forEach { n -> Panel { T(n.s("text")); Ends { Small("${n["by"]}, ${dayTime(n.n("created_at"))}"); val shared = n.yes("shared"); Tag(if (shared) "Family sees this" else "Staff only", icon = if (shared) "family" else "lock") } } } } }
            x.rows("blood_requests").takeIf { it.isNotEmpty() }?.let { Section("Blood") { it.forEach { r -> val s = r["status"]; Across { Grow { T("${r["units"]} × ${PART[r["part"]]?.lowercase()}", w = 5); Small("${r["reason"]}, ${dayTime(r.n("created_at"))}") }; Tag(if (s == "issued") "${r["issued"] ?: r["units"]} given" else if (s == "open") "Waiting" else "Cancelled", if (s == "issued") Tone.Good else if (s == "open") Tone.Warn else Tone.Plain) } } } }
            x.row("summary")?.get("diagnosis")?.let { Section("What was found") { T(it) } }
            Section("Health since birth") { Muted("Visits, tests, vaccines and papers from every hospital this patient has added."); Btn("Open the full record", Look.Plain, "care") { whole = true } }
            Section("Old reports") { Papers(p.id, listOf("old_report")) }
            x.rows("past").takeIf { it.isNotEmpty() }?.let { list -> Section("Earlier visits") { x.row("current")?.id?.takeIf { it != visitId }?.let { Btn("Back to the current visit", Look.Line) { app.go("patients", it) } }; Rows(list) { a -> Go(dateLabel(a.s("date")), a["reason"] ?: "No reason given") { app.go("patients", a.id) } } } }
        })
    }
    open?.let { o -> Sheet(SHEET[o]!!, close) { when (o) {
        "vitals" -> Readings(visitId, close); "note" -> NoteForm(visitId, close); "medicine", "test" -> OrderForm(visitId, o == "medicine", close); "fit" -> FitToGo(visitId, close); "leave" -> Leave(visitId, close); "theatre" -> BookTheatre(visitId, close)
        "blood" -> AskBlood(visitId, x["blood"], close); "allergy" -> Correct(visitId, allergies, x["blood"], close); "finish" -> FinishVisit(visitId, close); "charge" -> AddCharge(visitId, close)
    } } }
}
/** The newest value of each measure. A quick pulse check must not hide a low oxygen reading. */
@Composable
private fun LatestReadings(rows: List<Row>) {
    if (rows.isEmpty()) return; val first = rows.first().n("created_at")
    fun last(k: String) = rows.firstOrNull { it[k] != null }
    Section("Readings", { Small(dayTime(first)) }) { Reads {
        fun one(name: String, k: String, show: (Row) -> String, bad: (Double) -> Boolean) = last(k)?.let { r -> add(name, show(r), bad(r.dec(k)!!), dayTime(r.n("created_at")).takeIf { r.n("created_at") != first }) }
        one("Blood pressure", "sys", { "${it["sys"]}/${it["dia"] ?: "–"}" }) { it > 160 || it < 95 }; one("Pulse", "pulse", { it.s("pulse") }) { it > 110 || it < 50 }; one("Oxygen", "spo2", { "${it["spo2"]}%" }) { it < 94 }; one("Temperature", "temp", { "%.1f °C".format(Locale.ENGLISH, it.dec("temp")) }) { it >= 38 }; one("Pain", "pain", { "${it["pain"]}/10" }) { it >= 7 }
    } }
}
/** One line for each medicine, with its next time. The rest of the day follows in small print. */
@Composable
private fun Doses(x: Row, sent: List<String?>, doc: Boolean, d: Doer) {
    val left = x.rows("doses").filter { it["given_at"] == null && it.id !in sent }; val orders = x.rows("orders").associateBy { it.id }; if (left.isEmpty()) return; val now = Clock.now
    Section("Next doses") { left.distinctBy { it["order_id"] }.forEach { x1 -> val o = orders[x1["order_id"]]; val due = x1.n("due_at"); val late = due < now; val then = left.filter { it["order_id"] == x1["order_id"] && it.id != x1.id && it.n("due_at") < now + 86_400_000 }.joinToString(", ") { clockTime(it.n("due_at")) }
        Across { Grow { T(o?.s("name") ?: "", w = 5); Wrap { Small((if (late) "Due since " else "") + dayTime(due), color = if (late) C.bad else C.ink2); if (then.isNotEmpty()) Small("then $then"); if (o?.get("status") != "done") Tag("Pharmacy has not sent it", Tone.Warn) } }
            if (!doc && due < now + 3_600_000 && o?.get("status") == "done") Btn("Given", Look.Line, busy = d.busy == x1.id, a11y = "Given: ${o["name"]}") { d.run("dose.give", obj("id" to x1.id), tag = x1.id) } }
    } }
}
@Composable
private fun OrderRow(o: Row, canStop: Boolean, d: Doer) = Stack(8, Modifier.padding(16.dp)) {
    val i = o.row("details") ?: Row(NOTHING); val medicine = o["kind"] == "medicine"; val status = o["status"]; val bad = o.yes("flagged"); val outside = i.yes("outside")
    Across { Tile(if (medicine) "pill" else if (o["kind"] == "scan") "scan" else "lab"); T(o.s("name"), Modifier.weight(1f), w = 5, struck = status == "cancelled"); Tag(if (bad) (if (o["kind"] == "scan") "Not normal" else "Outside range") else if (outside && status == "done") "To get outside" else when (status) { "open" -> "Ordered"; "taken" -> if (o["kind"] == "scan") "Scan started" else "In the lab"; "check" -> "To be signed"; "done" -> if (medicine) "Given out" else "Result in"; else -> "Stopped" }, if (bad) Tone.Bad else if (status == "done") Tone.Good else Tone.Plain, if (bad) "alert" else null) }
    if (medicine) Small("${i["dose"]} at ${i.texts("times").joinToString(", ")} for ${i["days"]} days" + (if (outside) ". Bought from any pharmacy" else "") + (i["allergyReason"]?.let { ". Given despite allergy: $it" } ?: "")); o["result"]?.let { T(it) }
    var open by remember { mutableStateOf(false) }; if (!medicine && !outside && (status == "done" || status == "check")) Btn("Open report", Look.Plain, "file", a11y = "Open report: ${o["name"]}") { open = true }; if (open) ReportSheet(o.id, o.s("name")) { open = false }
    if (canStop && (status == "open" || (status == "done" && outside))) Sure("Stop this order", "Yes, stop ${o["name"]}", Look.Quiet, busy = d.busy == o.id, a11y = "Stop this order: ${o["name"]}") { d.run("order.cancel", obj("id" to o.id), "Stopped", o.id) }
}
