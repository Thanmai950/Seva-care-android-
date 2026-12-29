package com.sevacare.app.feature.patient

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

/** Choose a doctor, then one of that doctor's free days. Also moves a booking to another day. */
@Composable
fun Book(patientId: String, moving: Row? = null, start: String? = null, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var reason by typing(); var doctor by remember { mutableStateOf(start ?: moving?.row("doctor")?.get("id")) }; var wanted by remember { mutableStateOf(moving?.get("date") ?: today()) }
    val doctors = app.info?.rows("doctors") ?: emptyList(); val days = load("doctor.days", doctor?.let { obj("doctorId" to it) })
    val open = days.rows.filter { it.yes("open") }.take(7).map { it.s("day") to if (it["day"] == today()) "Today" else dateLabel(it.s("day")) }
    val day = open.find { it.first == wanted }?.first ?: open.firstOrNull()?.first; val same = moving != null && day == moving["date"] && doctor == moving.row("doctor")?.get("id")
    Pick("Doctor", doctors.map { it.id to join(it["name"], it["dept"]) }, doctor) { doctor = it }
    if (doctor != null) if (days.data == null) Loading(days.error) else if (open.isNotEmpty()) Pick("Day", open, day) { wanted = it } else Notice("This doctor has no free day in the next two weeks. Choose another doctor", Tone.Warn)
    doctors.find { it.id == doctor }?.num("fee")?.takeIf { it > 0 }?.let { Muted("Consultation fee ${rupees(it)}") }
    if (moving == null) Field("What is the problem? (optional)", reason, { reason = it }, max = 200)
    Send(d, if (moving != null) "Move the booking" else "Get a token", doctor != null && day != null && !same) {
        if (moving != null) d.run("visit.rebook", obj("visitId" to moving.id, "doctorId" to doctor, "date" to day), "Booking moved") { done() } else d.run("visit.book", obj("patientId" to patientId, "doctorId" to doctor, "date" to day, "reason" to reason)) { done() }
    }
}
