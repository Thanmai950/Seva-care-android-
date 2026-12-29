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
import androidx.compose.runtime.saveable.rememberSaveable
import java.util.Locale

private val STATE = mapOf("booked" to "Not here yet", "arrived" to "Waiting", "with_doctor" to "With you", "after_doctor" to "Seen", "ended" to "Seen")

/** Patients on the left and the open chart on the right for tablets; one at a time on a phone. */
@Composable
fun Patients(id: String?) {
    val app = LocalApp.current; val got = load("care.list"); val nurse = app.role == "nurse"; val side = roomy
    val x = got.row ?: return Page("Patients") { Loading(got.error) }
    val ipd = x.rows("ipd").sortedByDescending { it.n("dosesDue") }; val opd = x.rows("opd"); fun ward(v: Row) = v.row("bed")?.s("ward") ?: ""
    val groups = (listOf("Today’s tokens" to opd) + if (nurse) ipd.map(::ward).distinct().map { w -> w to ipd.filter { ward(it) == w } } else listOf("In the wards" to ipd)).filter { it.second.isNotEmpty() }
    // On a big screen the person who is in the room now is opened first, and stays open when the list changes.
    var kept by rememberSaveable { mutableStateOf<String?>(null) }
    val current = id ?: if (side) kept ?: (opd.find { it["status"] == "with_doctor" } ?: opd.find { it["status"] == "arrived" } ?: ipd.firstOrNull())?.id else null
    SideEffect { if (current != null) kept = current }
    val list = @Composable { m: Modifier -> Column(m.verticalScroll(rememberScrollState()).padding(top = 16.dp, bottom = 40.dp)) {
        T("Patients", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), S.title, 6, heading = true)
        groups.forEach { (name, all) -> Small(name, Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() }); all.forEach { v -> PatientRow(v, v.id == current, nurse) { app.go("patients", v.id) }; Hair() } }
        if (groups.isEmpty()) Empty("No patients right now")
    } }
    if (side) Row(Modifier.fillMaxSize()) { list(Modifier.width(320.dp).fillMaxHeight()); Box(Modifier.width(1.dp).fillMaxHeight().background(C.hair)); CompositionLocalProvider(LocalRoom provides LocalRoom.current - 320.dp) { Box(Modifier.weight(1f)) { if (current != null) key(current) { Chart(current, null) } else Empty("Choose a patient", "doctor") } } }
    else if (current != null) Chart(current) { app.go("patients") } else list(Modifier.fillMaxSize())
}
@Composable
private fun PatientRow(v: Row, on: Boolean, nurse: Boolean, open: () -> Unit) = Row(Modifier.fillMaxWidth().background(if (on) C.floor else Color.White).clickable(role = Role.Button, onClick = open).semantics { selected = on }.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    T(v.row("bed")?.s("number") ?: v.s("token"), Modifier.widthIn(min = 44.dp), S.lead, 6, if (v.yes("ended")) C.ink3 else C.ink, TextAlign.Center); Grow { T(v.row("patient")!!.s("name"), w = 5, lines = 1); Small(v["reason"] ?: "No reason given", lines = 1) }
    val r = v.row("vitals"); val o2 = r?.n("spo2") ?: 0; val hot = r?.dec("temp") ?: 0.0; val status = v["status"]
    if (nurse && v.n("dosesDue") > 0) Tag("${v["dosesDue"]} due", Tone.Warn, "pill") else if (o2 in 1..93) Tag("Oxygen $o2%", Tone.Bad, "alert") else if (hot >= 38.5) Tag("Fever ${"%.1f".format(Locale.ENGLISH, hot)}°", Tone.Bad, "alert") else if (v["kind"] == "opd") Tag(STATE[status] ?: "", if (status == "with_doctor") Tone.Good else Tone.Plain) else if (status != "admitted") Tag("Going home")
}
