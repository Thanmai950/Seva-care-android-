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
import com.sevacare.app.feature.patient.Book

/** The coming days. People whose doctor is away come first, because they need a call. */
@Composable
fun Bookings() {
    val app = LocalApp.current; val got = load("bookings.list"); val d = doer(); var q by typing(); var doctor by typing("all"); var move by remember { mutableStateOf<Row?>(null) }
    val gone = got.rows.count { it.yes("away") }
    Page("Bookings", big = if (got.data != null) "${got.rows.size}" else null, sub = "booked in the coming days", alert = if (gone > 0) "$gone to move" else null) { ShowList(got) { all ->
        val doctors = listOf("all" to "Everyone") + (app.info?.rows("doctors") ?: emptyList()).filter { x -> all.any { it.row("doctor")?.id == x.id } }.map { it.id to it.s("name") }
        val list = all.filter { (doctor == "all" || it.row("doctor")?.id == doctor) && matches(q, it.row("patient")?.get("name"), it.row("patient")?.get("phone")) }; val away = list.filter { it.yes("away") }; val rest = list - away.toSet()
        Stack(24) {
            if (all.size > 6) Search(q, { q = it }, "Find a booking", "Name or phone number"); if (doctors.size > 2) Pick("Doctor", doctors, doctor) { doctor = it }; Problem(d)
            if (away.isNotEmpty()) Section("Doctor is away, ${away.size} to move") { Notice("Call these people and move them to another day or doctor", Tone.Warn); Rows(away) { Booking(it, d) { move = it } } }
            rest.map { it.s("date") }.distinct().forEach { day -> Section(if (day == today()) "Today" else dateLabel(day)) { Rows(rest.filter { it["date"] == day }) { Booking(it, d) { move = it } } } }
            if (list.isEmpty()) Empty(if (all.isNotEmpty()) "No booking matches" else "No bookings yet. Book a doctor from the front desk", "calendar")
        }
    } }
    move?.let { m -> Sheet("Move ${m.row("patient")?.get("name")}", { move = null }) { Book(m.row("patient")!!.id, m) { move = null } } }
}
@Composable
private fun Booking(b: Row, d: Doer, move: () -> Unit) {
    val context = LocalContext.current; val p = b.row("patient")!!; val name = p.s("name")
    Ends(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { Beside(12) { Face(name, 44.dp); Column(Modifier.weight(1f, false)) { T("${b["token"]}. $name", w = 6); Small((if (b.yes("away")) dateLabel(b.s("date")) + ". " else "") + listOfNotNull(b.row("doctor")?.get("name"), b["reason"]).joinToString(". ")) } }
        Beside { p["phone"]?.let { IconBtn("phone", "Call $name", C.brand) { dial(context, it) } }; Btn("Move", Look.Quiet, a11y = "Move booking for $name", press = move); Sure("Cancel", "Yes, cancel it", Look.Quiet, busy = d.busy == b.id, a11y = "Cancel booking for $name") { d.run("visit.cancel", obj("visitId" to b.id), "Booking cancelled", b.id) } } }
}
