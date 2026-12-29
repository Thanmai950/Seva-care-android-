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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.RoundedCornerShape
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
    fun ill(v: Row) = v.row("vitals")?.let { r -> r.n("spo2") in 1..93 || (r.dec("temp") ?: 0.0) >= 38.5 } == true
    val need = (opd + ipd).count { !it.yes("ended") && ill(it) }
    val counts = listOf(if (nurse) Triple("doses due", ipd.count { it.n("dosesDue") > 0 }, false) else Triple("waiting", opd.count { it["status"] == "arrived" }, false), Triple("in the wards", ipd.size, false), Triple(if (need == 1) "needs you" else "need you", need, need > 0))
    val glance = @Composable { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { counts.forEach { (name, n, bad) -> Column(Modifier.weight(1f).lift(RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 12.dp).semantics(true) {}) { OnCard { T("$n", size = S.title, w = 8, color = if (bad) C.bad else C.brand); Small(name, lines = 1) } } } } }
    val people = @Composable { groups.forEach { (name, all) -> Stack(10) { T(name, Modifier.padding(top = 4.dp), w = 6, heading = true); all.forEach { v -> PatientRow(v, v.id == current, nurse) { app.go("patients", v.id) } } } }; if (groups.isEmpty()) Empty("No patients right now") }
    val list = @Composable { m: Modifier -> Column(m.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 40.dp), Arrangement.spacedBy(14.dp)) { T("Patients", size = S.title, w = 6, heading = true); glance(); people() } }
    if (side) Row(Modifier.fillMaxSize()) { list(Modifier.width(360.dp).fillMaxHeight()); Box(Modifier.width(1.dp).fillMaxHeight().background(C.hair)); CompositionLocalProvider(LocalRoom provides LocalRoom.current - 360.dp) { Box(Modifier.weight(1f)) { if (current != null) key(current) { Chart(current, null) } else Empty("Choose a patient", "doctor") } } }
    else if (current != null) Chart(current) { app.go("patients") } else Page("Patients", top = { glance() }, dip = 96.dp) { people() }
}
@Composable
private fun PatientRow(v: Row, on: Boolean, nurse: Boolean, open: () -> Unit) = Row(Modifier.fillMaxWidth().lift(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).then(if (on) Modifier.border(2.dp, C.brand, RoundedCornerShape(18.dp)) else Modifier).clickable(role = Role.Button, onClick = open).semantics { selected = on }.heightIn(min = 72.dp).padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Box(Modifier.alpha(if (v.yes("ended")) .55f else 1f), Alignment.BottomCenter) { Box(Modifier.padding(bottom = 8.dp)) { Face(v.row("patient")!!.s("name"), 50.dp) }; T(v.row("bed")?.s("number") ?: v.s("token"), Modifier.background(Color.White, RoundedCornerShape(9.dp)).padding(2.dp).background(C.night, RoundedCornerShape(7.dp)).padding(horizontal = 6.dp), 12.sp, 6, Color.White, lines = 1) }
    Grow { T(v.row("patient")!!.s("name"), w = 6, lines = 1); Small(v["reason"] ?: "No reason given", lines = 1) }
    val r = v.row("vitals"); val o2 = r?.n("spo2") ?: 0; val hot = r?.dec("temp") ?: 0.0; val status = v["status"]
    if (nurse && v.n("dosesDue") > 0) Tag("${v["dosesDue"]} due", Tone.Warn, "pill") else if (o2 in 1..93) Tag("Oxygen $o2%", Tone.Bad, "alert") else if (hot >= 38.5) Tag("Fever ${"%.1f".format(Locale.ENGLISH, hot)}°", Tone.Bad, "alert") else if (v["kind"] == "opd") Tag(STATE[status] ?: "", if (status == "with_doctor") Tone.Good else Tone.Plain) else if (status != "admitted") Tag("Going home")
}
