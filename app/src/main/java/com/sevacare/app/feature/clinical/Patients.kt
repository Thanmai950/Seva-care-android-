package com.sevacare.app.feature.clinical

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.material3.LocalContentColor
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
    val app = LocalApp.current; val got = load("care.list"); val nurse = app.role == "nurse"; val side = roomy && wideScreen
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
    val people = @Composable { groups.forEach { (name, all) -> Stack(12) { T(name, size = 17.sp, w = 6, heading = true); Rows(all) { v -> PatientRow(v, side && v.id == current, nurse) { app.go("patients", v.id) } } } }; if (groups.isEmpty()) Empty("No patients right now") }
    val list = @Composable { Page("Patients", big = "${counts[0].second}", sub = "${counts[0].first}, ${counts[1].second} ${counts[1].first}", alert = if (need > 0) "$need ${counts[2].first}" else null) { people() } }
    if (side) Row(Modifier.fillMaxSize().background(C.floor).padding(24.dp), Arrangement.spacedBy(20.dp)) {
        CompositionLocalProvider(LocalRoom provides 300.dp) { Box(Modifier.width(340.dp).fillMaxHeight().clip(ROUND).background(Color.White)) { OnCard { list() } } }
        CompositionLocalProvider(LocalRoom provides LocalRoom.current - 408.dp) { Box(Modifier.weight(1f).fillMaxHeight().clip(ROUND).background(Color.White)) { OnCard { if (current != null) key(current) { Chart(current, null) } else Empty("Choose a patient", "doctor") } } }
    } else if (current != null) Chart(current) { app.go("patients") } else list()
}
@Composable
private fun PatientRow(v: Row, on: Boolean, nurse: Boolean, open: () -> Unit) = CompositionLocalProvider(LocalContentColor provides if (on) Color.White else C.ink, LocalWall provides on) { Row(Modifier.fillMaxWidth().background(if (on) C.brand else Color.Transparent).clickable(role = Role.Button, onClick = open).semantics { selected = on }.heightIn(min = 62.dp).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Box(Modifier.alpha(if (v.yes("ended")) .55f else 1f), Alignment.BottomCenter) { Box(Modifier.padding(bottom = 7.dp)) { Face(v.row("patient")!!.s("name"), 44.dp, lime = on) }; T(v.row("bed")?.s("number") ?: v.s("token"), Modifier.background(if (on) C.brandDark else C.brand, RoundedCornerShape(9.dp)).padding(horizontal = 6.dp), 12.sp, 6, Color.White, lines = 1) }
    Grow { T(v.row("patient")!!.s("name"), w = 6, lines = 1); Small(v["reason"] ?: "No reason given", lines = 1) }
    val r = v.row("vitals"); val o2 = r?.n("spo2") ?: 0; val hot = r?.dec("temp") ?: 0.0; val status = v["status"]
    if (nurse && v.n("dosesDue") > 0) Tag("${v["dosesDue"]} due", Tone.Warn, "pill") else if (o2 in 1..93) Tag("Oxygen $o2%", Tone.Bad, "alert") else if (hot >= 38.5) Tag("Fever ${"%.1f".format(Locale.ENGLISH, hot)}°", Tone.Bad, "alert") else if (v["kind"] == "opd") Tag(STATE[status] ?: "", if (status == "with_doctor") Tone.Good else Tone.Plain) else if (status != "admitted") Tag("Going home")
} }
