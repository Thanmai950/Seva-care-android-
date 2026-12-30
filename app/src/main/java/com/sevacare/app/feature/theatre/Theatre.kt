package com.sevacare.app.feature.theatre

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

private val SAFE = listOf("identity" to "Right patient", "consent" to "Consent signed", "site" to "Right place marked", "allergies" to "Allergies read out", "fasting" to "Empty stomach")

/** The day in each theatre. An operation can start only when every safety check is ticked. */
@Composable
fun Theatre() {
    val app = LocalApp.current; var day by typing(today()); val got = load("theatre.day", obj("day" to day)); val d = doer(); val hands = app.role in listOf("doctor", "nurse")
    val o = got.row?.rows("list")?.let { l -> l.find { it["status"] == "running" } ?: l.find { it["status"] == "planned" } }
    Page("Theatre", kick = if (o != null) "Next operation" else "Operations", sub = o?.let { join(clockTime(it.n("start_at")), it["name"], it.row("patient")?.get("name"), it["theatre"]) } ?: "Nothing left to start on this day", aside = { Stepper("Day", if (day == today()) "Today" else dateLabel(day)) { day = dayPlus(day, it.toLong()) } }) {
        Problem(d)
        Show(got) { x -> val list = x.rows("list"); val rooms = x.texts("theatres"); if (rooms.isEmpty()) Empty("An administrator can add theatres in Setup", "theatre") else
            Tiles((rooms + list.map { it.s("theatre") }).distinct(), 320.dp, 24) { name -> Section(name) { val mine = list.filter { it["theatre"] == name }; if (mine.isEmpty()) Muted("Free all day"); mine.forEach { Operation(it, hands, d) } } } }
        if (app.role == "doctor") Small("To book an operation, open the patient and choose Operation.")
    }
}
@Composable
private fun Operation(o: Row, hands: Boolean, d: Doer) {
    val app = LocalApp.current; val status = o["status"]; val running = status == "running"; val checks = o.texts("checks"); val p = o.row("patient"); val allergies = p?.texts("allergies") ?: emptyList(); val id = obj("id" to o.id)
    Card(if (running) C.brand else C.hair, running) {
        Across { T("${clockTime(o.n("start_at"))}, ${o["minutes"]} min", Modifier.weight(1f), w = 6); if (running) Wait(o.n("began_at"), o.n("minutes")) else if (status == "done") Tag("Finished", Tone.Good) else Tag("Planned") }
        Column { Lead(o.s("name")); T(join(p?.get("name"), o["bed"])); Small(o.s("doctor")); if (allergies.isNotEmpty()) Small("Allergic to ${allergies.joinToString(", ")}", color = C.bad, w = 5) }
        if (hands && status == "planned") {
            Column { SAFE.forEach { (k, name) -> val on = k in checks; Toggle(name, on) { if (d.busy == null) d.run("theatre.check", obj("id" to o.id, "check" to k, "on" to !on), tag = o.id + k) } } }
            Wrap { Btn("Start operation", Look.Line, busy = d.busy == o.id, on = checks.size >= SAFE.size) { d.run("theatre.start", id, "Started. The family can see it", o.id) }; if (o["doctor_id"] == app.me?.id) Sure("Cancel", "Yes, cancel the operation", Look.Quiet, a11y = "Cancel ${o["name"]}") { d.run("theatre.cancel", id, "Operation cancelled") } }
        }
        if (hands && running) Btn("Operation finished", Look.Line, "check", d.busy == o.id) { d.run("theatre.finish", id, "Finished and added to the bill", o.id) }
    }
}
@Composable
fun BookTheatre(visitId: String, done: () -> Unit) {
    val d = doer(); val catalog = load("catalog"); val rooms = load("theatre.day", obj("day" to today())); var code by remember { mutableStateOf<String?>(null) }; var room by remember { mutableStateOf<String?>(null) }; var day by typing(today()); var time by typing("10:00"); var minutes by typing("60")
    if (catalog.data == null || rooms.data == null) return Loading(rooms.error ?: catalog.error)
    Pick("Operation", catalog.rows.filter { it["category"] == "procedure" }.map { it.id to it.s("label") }, code) { code = it }; Pick("Theatre", rooms.row!!.texts("theatres").map { it to it }, room) { room = it }; DateField("Day", day, { day = it }, min = today()); TimeField("Start", time, { time = it }); Field("Minutes", minutes, { minutes = it }, keys = Keys.Number, max = 4)
    Small("The price is added to the bill when the operation finishes. The family sees when it starts and ends.")
    Send(d, "Book", code != null && room != null) { d.run("theatre.book", obj("visitId" to visitId, "theatre" to room, "code" to code, "day" to day, "time" to time, "minutes" to (minutes.toIntOrNull() ?: 0)), "Operation booked") { done() } }
}
