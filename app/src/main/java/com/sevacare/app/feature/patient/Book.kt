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
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.sevacare.app.core.*
import com.sevacare.app.ui.*

/** The hour a doctor starts or stops, the way people say it. */
fun hourOf(x: String) = clockTime(java.time.OffsetDateTime.parse("2026-01-01T$x:00+05:30").toInstant().toEpochMilli())

/** Choose a department, a doctor and one of that doctor's free days. Also moves a booking to another day. */
@Composable
fun Book(patientId: String, moving: Row? = null, start: String? = null, side: Boolean = false, done: (Row?) -> Unit) {
    val app = LocalApp.current; val d = doer(); var reason by typing(); var dept by typing(); var doctor by remember { mutableStateOf(start ?: moving?.row("doctor")?.get("id")) }; var wanted by remember { mutableStateOf(moving?.get("date") ?: today()) }
    val all = app.info?.rows("doctors") ?: emptyList(); val depts = all.mapNotNull { it["dept"] }.distinct().sorted(); val days = load("doctor.days", doctor?.let { obj("doctorId" to it) })
    val open = days.rows.filter { it.yes("open") }.take(8); val day = (open.find { it["day"] == wanted } ?: open.firstOrNull())?.get("day"); val same = moving != null && day == moving["date"] && doctor == moving.row("doctor")?.get("id"); val chosen = all.find { it.id == doctor }
    val split = side && roomy; val sight = remember { BringIntoViewRequester() }; var high by remember { mutableFloatStateOf(0f) }; val ground = LocalDensity.current
    // The free days are below the doctors on a phone, so they come into sight.
    if (side) LaunchedEffect(doctor, open.size) { if (doctor != null && open.isNotEmpty()) { repeat(3) { withFrameNanos {} }; sight.bringIntoView(Rect(0f, 0f, 1f, high + with(ground) { 110.dp.toPx() })) } }
    val who: @Composable () -> Unit = { Stack(12) {
        if (depts.size > 1) FlowRow(Modifier.selectableGroup().semantics { contentDescription = app.t("department") }, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Chip(app.t("everyone"), dept.isEmpty(), true, Role.RadioButton) { dept = "" }; depts.forEach { x -> Chip(x, dept == x, true, Role.RadioButton) { dept = x } } }
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(10.dp)) { all.filter { dept.isEmpty() || it["dept"] == dept || it.id == doctor }.forEach { x -> val on = x.id == doctor
            Row(Modifier.fillMaxWidth().then(if (on) Modifier.lift(DOC) else Modifier).clip(DOC).background(Color.White).border(2.dp, if (on) C.brand else C.hair, DOC).clickable(role = Role.RadioButton) { doctor = x.id }.semantics(true) { selected = on }.padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Face(x.s("name"), 54.dp, lit = on); Grow { T(x.s("name"), size = S.lead, w = 6); Small(join(x["title"], x["dept"])); if (x["from"] != null && x["to"] != null) Small("${hourOf(x.s("from"))} – ${hourOf(x.s("to"))}") }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.background(C.floor, PILL).padding(horizontal = 10.dp, vertical = 4.dp)) { T(rupees(x.n("fee")), size = S.small, w = 6) }; if (on) Box(Modifier.size(24.dp).background(C.brand, CircleShape), Alignment.Center) { Icon("check", 14.dp, Color.White) } }
            } } }
    } }
    val pick: @Composable () -> Unit = { Stack(14, Modifier.bringIntoViewRequester(sight).onSizeChanged { high = it.height.toFloat() }) {
        if (doctor != null) { T(app.t("pickDay"), size = S.lead, w = 6, heading = true)
            if (days.data == null) Loading(days.error) else if (open.isEmpty()) Notice(app.t("noFreeDay"), Tone.Warn)
            else Tiles(open, 100.dp, 8) { x -> val on = x["day"] == day
                Column(Modifier.heightIn(min = 48.dp).clip(CARD).background(if (on) C.brand else Color.White).border(1.dp, if (on) C.brand else C.line, CARD).clickable(role = Role.RadioButton) { wanted = x.s("day") }.semantics(true) { selected = on }.padding(12.dp)) { T(if (x["day"] == today()) app.t("dayToday") else dateLabel(x.s("day")), size = 14.sp, w = 6, color = if (on) Color.White else C.ink); T(app.t("tokensLeft", "x" to x["left"]), size = S.small * .92f, color = if (on) C.onBrand else C.ink2) } }
            if (moving == null) Field(app.t("problem"), reason, { reason = it }, max = 200) }
        Problem(d)
        if (doctor != null || split) { val panel = side && !split; Row((if (panel) Modifier.lift(DOC, true) else Modifier).fillMaxWidth().background(if (panel) Color.White else C.floor, DOC).padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Grow { if (chosen != null) { T(chosen.s("name"), w = 6, lines = 1); Small("${app.t("fee")} ${rupees(chosen.n("fee"))}") } else Muted(app.t("chooseDoctor")) }
            Btn(app.t(if (moving != null) "moveIt" else "getToken"), busy = d.busy != null, on = doctor != null && day != null && !same) {
                if (moving != null) d.run("visit.rebook", obj("visitId" to moving.id, "doctorId" to doctor, "date" to day), "Booking moved") { done(null) } else d.run("visit.book", obj("patientId" to patientId, "doctorId" to doctor, "date" to day, "reason" to reason)) { done(it.row()) } } } }
    } }
    if (split) Columns({ who() }, { Card { pick() } }) else { who(); pick() }
}
private val DOC = RoundedCornerShape(20.dp)
private val BRING = listOf("bringId" to "scan", "bringOld" to "file", "bringCard" to "shield")

/** Booking a doctor, and the token that comes out of it. */
@Composable
fun BookPage() {
    val app = LocalApp.current; var made by remember { mutableStateOf<Row?>(null) }; val home = load("home", app.ofPatient); val v = made
    if (v == null) return Page(app.t("bookVisit"), sub = app.info?.s("hospital")) { Book(app.pid, side = true) { made = it } }
    val who = app.info?.rows("doctors")?.find { it.id == v["doctor_id"] }
    Page(app.t("booked"), narrow = true, scroll = remember { ScrollState(0) }) {
        Ticket(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Across(top = true) { Grow(4) { Tag(app.t("booked"), Tone.Good, "check"); Small(app.info?.s("hospital") ?: ""); T("${app.t("token")} ${v["token_no"]}", size = 32.sp, w = 8) }; home.row?.row("patient")?.get("uhid")?.let { Qr(it, 92.dp) } }
            CutLine()
            who?.let { x -> Across { Face(x.s("name"), 52.dp); Grow { Lead(x.s("name")); Small(x.s("dept")) } }
                Wrap(16) { Fact("calendar", if (v["date"] == today()) app.t("dayToday") else fullDate(v.s("date"))); if (x["from"] != null) Fact("clock", "${hourOf(x.s("from"))} – ${hourOf(x.s("to"))}"); Fact("price", "${app.t("fee")} ${rupees(x.n("fee"))}") } }
        }
        Section(app.t("bring")) { Rows(BRING) { (word, icon) -> Item { Tile(icon); T(app.t(word), Modifier.weight(1f), w = 5) } } }
        Btn(app.t("seeQueue"), full = true) { app.go("home") }; Btn(app.t("bookVisit"), Look.Line, full = true) { made = null }
    }
}
@Composable private fun Fact(icon: String, text: String) = Beside { Icon(icon, 18.dp, C.onBrand); T(text) }
