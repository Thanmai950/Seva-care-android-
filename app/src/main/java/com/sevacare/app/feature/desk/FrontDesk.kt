package com.sevacare.app.feature.desk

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
import com.sevacare.app.feature.billing.Waiting
import com.sevacare.app.feature.insurance.Papers
import com.sevacare.app.feature.patient.Book

/** Find someone, check them in, register them, or give them a bed. */
@Composable
fun FrontDesk(find: String? = null) {
    val app = LocalApp.current; val got = load("desk.today"); val beds = load("beds", if (app.has("wards")) obj() else null); val d = doer(); var q by typing(find ?: ""); var open by remember { mutableStateOf<String?>(null) }; var pick by remember { mutableStateOf<Row?>(null) }; val close = { open = null }
    val found = load("patients.search", if (q.trim().length > 2) obj("q" to q) else null)
    LaunchedEffect(find) { find?.let { q = it } }
    Page("Front desk", sub = "Arrivals, new patients and beds", aside = { if (app.has("wards")) Btn("Emergency", Look.Danger, "alert") { open = "emergency" }; Btn("Check a pass", Look.Plain, "shield") { open = "pass" }; Btn("New patient", icon = "plus") { d.error = null; open = "new" } }) { Show(got) { x ->
        val opd = x.rows("opd"); val coming = opd.filter { it["status"] == "booked" }; val here = opd.filter { it["status"] !in listOf("booked", "ended") }; val ipd = x.rows("ipd")
        Stats(Stat("Still expected", "${coming.size}", "calendar"), Stat("Here now", "${here.size}", "clock"), if (beds.data != null) Stat("Free beds", "${beds.rows.count { it["status"] == "free" }}", "bed", "of ${beds.rows.size}", lit = true) else null, Stat("In the wards", "${ipd.size}", "family"))
        Card { Search(q, { q = it }, "Find a patient", "Name, phone number or hospital number. A scanner can type it from the patient’s code") }
        if (found.data != null) { if (found.rows.isEmpty()) Muted("No match. Register them as a new patient") else Rows(found.rows) { p -> Go(p.s("name"), join(p["uhid"], p["phone"]), before = { Face(p.s("name"), 44.dp) }) { pick = p } } }
        if (open == null) Problem(d)
        val columns: List<@Composable () -> Unit> = listOf(
            { Section("Expected today, ${coming.size}") { if (coming.isEmpty()) Muted("Everyone with a booking has arrived"); Rows(coming) { v -> val name = v.row("patient")!!.s("name"); Item { Face(name, 40.dp); Grow { T("${v["token"]}. $name", w = 6); Small(v.s("doctor")) }; Btn("Check in", busy = d.busy == v.id, a11y = "Check in $name") { d.run("visit.arrive", obj("visitId" to v.id), "Checked in", v.id) } } } } },
            { Section("Here now, ${here.size}") { Rows(here) { v -> Item { Face(v.row("patient")?.s("name") ?: "", 44.dp); Grow(4) { T("${v["token"]}. ${v.row("patient")?.get("name")}", w = 6); Waiting(v.rows("waiting")) } } } } },
            { Section("In the wards, ${ipd.size}") { Rows(ipd) { v -> val p = v.row("patient")!!; Item({ pick = p }) { Face(p.s("name"), 44.dp); Grow(4) { Across { T(p.s("name"), Modifier.weight(1f), w = 6); if (p.yes("unknown")) Tag("Name needed", Tone.Warn); Muted(v.row("bed")?.s("number") ?: "") }; Waiting(v.rows("waiting")) } } } } })
        if (LocalRoom.current >= 1000.dp) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { columns.forEach { Box(Modifier.weight(1f)) { it() } } } else Columns({ columns[0](); columns[1]() }, { columns[2]() })
    } }
    when (open) {
        "new" -> Sheet("New patient", close) { PatientForm(d, "Register") { d.run("patient.create", obj(*it), "Registered") { p -> open = null; pick = p.row() } } }
        "emergency" -> Sheet("Emergency patient", close) { Emergency(close) }
        "pass" -> Sheet("Check an attender pass", close) { PassCheck() }
    }
    pick?.let { p -> Sheet(p.s("name"), { pick = null }) { PatientDesk(p, got.row?.rows("ipd")?.find { it.row("patient")?.id == p.id }) { pick = null } } }
}
@Composable
private fun PassCheck() {
    val d = doer(); var code by typing(); var r by remember { mutableStateOf<Row?>(null) }
    Field("Pass code", code, { code = it; r = null }, keys = Keys.Capitals, max = 8)
    r?.let { if (it.yes("ok")) Notice("${it["name"]}, ${it.s("relation").lowercase()}. Allowed to visit ${it["bed"]}", Tone.Good, "check") else Notice("This pass is not valid now") }
    Send(d, "Check", code.length >= 6) { d.run("pass.check", obj("code" to code)) { r = it.row() } }
}
/** Everything the front desk can do for one person. */
@Composable
private fun PatientDesk(p: Row, stay: Row?, done: () -> Unit) {
    val app = LocalApp.current; val context = LocalContext.current; val d = doer(); var mode by typing(if (p.yes("unknown")) "edit" else if (stay != null) "move" else "book"); var bed by remember { mutableStateOf<String?>(null) }
    p["phone"]?.let { n -> Across { Muted(join(p["uhid"], n), Modifier.weight(1f)); IconBtn("phone", "Call ${p["name"]}", C.brand) { dial(context, n) } } }
    Pick("What would you like to do?", (if (stay != null) listOf("move" to "Change bed", "book" to "Book a doctor") else listOf("book" to "Book a doctor") + if (app.has("wards")) listOf("admit" to "Admit to a bed") else emptyList()) + ("edit" to "Correct details"), mode) { mode = it }
    when (mode) {
        "edit" -> EditPatient(p.id, done); "book" -> Book(p.id) { done() }; "admit" -> Admit(p.id, done)
        "move" -> { BedPick(bed) { bed = it }; Send(d, "Move patient", bed != null) { d.run("visit.move", obj("visitId" to stay!!.id, "bedId" to bed), "Moved") { done() } } }
    }
    Hair(); Section("Papers") { Papers(p.id) }
}
