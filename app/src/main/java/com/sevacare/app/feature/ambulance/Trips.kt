package com.sevacare.app.feature.ambulance

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import kotlinx.coroutines.delay

private class Way(val word: String, val icon: String, val press: () -> Unit)
private val NEXT = mapOf("sent" to "going", "going" to "there", "there" to "moving", "moving" to "done")

/** The driver's whole job on one screen: where to go, one big button for the next step, and the two people to call. */
@Composable
fun Trips() {
    val app = LocalApp.current; val context = LocalContext.current; val got = load("trips.mine"); val d = doer(); val where = whereabouts(); var km by typing(); var tell by remember { mutableStateOf<String?>(null) }
    val list = got.row?.rows("open") ?: emptyList(); val road = list.firstOrNull()?.takeIf { it["status"] in listOf("going", "moving") }?.id
    fun send(id: String, p: Place) = app.launch { runCatching { app.call("trip.place", obj("id" to id, "lat" to p.lat, "lng" to p.lng)) } }
    // While a trip is open, and only then, the hospital hears where the ambulance is.
    LaunchedEffect(road) { if (road != null && !where.sample) while (true) { delay(30_000); where.now()?.let { send(road, it) } } }
    Page(app.t("trips"), narrow = true, sub = app.t("tripsToday", "x" to (got.row?.rows("today")?.size ?: 0))) { Show(got) { all -> val home = all.row("hospital") ?: Row(NOTHING); val x = list.firstOrNull()
        if (x == null) Empty(app.t("noTrips"), "ambulance") else { val status = x.s("status"); val to = NEXT[status] ?: "done"; val coming = x["way"] == "in"; val toUs = coming == (status == "moving"); val left = minutesTo(x, Clock.now)
            Ticket(gap = 12) {
                Ends { Wrap { if (x.yes("urgent")) Tag(app.t("emergency"), Tone.Bad, "alert"); x.num("whenAt")?.let { Tag(dayTime(it), icon = "calendar") } }; Small(join(x["vehicle"], x["code"])) }
                Column { Small(app.t(if (coming) "toHospital" else "toHome")); T(if (toUs) home.s("name") else x["address"] ?: app.t("landmark"), size = 22.sp, heading = true); left?.let { T(if (it <= 1) app.t("anyMinute") else app.t("aboutMin", "x" to it), w = 6, color = C.sun) } }
                CutLine()
                T(join(x["name"], x["need"]?.let { app.t("e_$it") }), w = 6); join(x["move"]?.let { app.t("mv_$it") }, if (x.yes("oxygen")) app.t("needOxygen") else null).takeIf { it.isNotEmpty() }?.let { Small(it) }; x["note"]?.let { T(it) }
                if (x["ready"] != null && coming) Across { Icon("check", 20.dp, C.sun); T(app.t("comeTo", "x" to x.s("ready")), w = 6) }
                if (status == "moving") Field(app.t("kmDriven"), km, { km = it }, keys = Keys.Number, max = 4)
                Problem(d)
                // The step is saved at once. Where the ambulance is follows a moment later.
                Btn(app.t("st_$to"), icon = if (status == "moving") "check" else "ahead", full = true, busy = d.busy != null, modifier = Modifier.heightIn(min = 62.dp)) { d.run("trip.step", some("id" to x.id, "to" to to, "km" to km.toLongOrNull().takeIf { to == "done" }), app.t("st_$to")) { if (to == "done") km = "" else if (!where.sample) where.find { p -> send(x.id, p) } } }
                Tiles(listOfNotNull(wayTo(if (toUs) home else x)?.let { m -> Way("openMap", "pin") { browse(context, m) } }, Way("callFamily", "phone") { dial(context, x.s("phone")) }, home["phone"]?.let { p -> Way("callHospital", "phone") { dial(context, p) } }), 140.dp, 8) { w -> Btn(app.t(w.word), Look.Plain, w.icon, full = true, press = w.press) }
            }
            if (coming && status in listOf("there", "moving")) { val told = x.row("state") != null; Card(press = { tell = x.id }) { Across { Tile("care", red = !told); Lead(app.t("tellTeam"), Modifier.weight(1f)); if (told) Tag(app.t("told"), Tone.Good, "check") else Icon("right", 18.dp, C.ink2) } } }
        }
        Rows(list.drop(1)) { y -> Item { Tile("ambulance", red = y.yes("urgent")); Grow { T(y.s("name"), w = 6); y["address"]?.let { Small(it) }; y.num("whenAt")?.let { Small(dayTime(it), w = 6) } }; IconBtn("phone", app.t("callFamily"), C.brand) { dial(context, y.s("phone")) } } }
        Rows(all.rows("today")) { y -> Item { Icon("check", 22.dp, C.brand); Grow { T(y.s("name"), w = 5); Small(join(y["vehicle"], "${y["km"]} km")) }; Muted(clockTime(y.n("doneAt"))) } }
    } }
    tell?.let { id -> Sheet(app.t("tellTeam"), { tell = null }) { TripState(id) { tell = null } } }
}
/** How the patient is, in a few presses, sent ahead to the emergency room. */
@Composable
private fun TripState(id: String, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var awake by remember { mutableStateOf<String?>(null) }; var breathing by remember { mutableStateOf<String?>(null) }; var bleeding by remember { mutableStateOf(false) }; var pulse by typing(); var spo2 by typing(); var note by typing()
    Pick(app.t("isAwake"), listOf("yes", "drowsy", "no").map { it to app.t("aw_$it") }, awake) { awake = it }; Pick(app.t("isBreathing"), listOf("well", "hard", "no").map { it to app.t("br_$it") }, breathing) { breathing = it }; Toggle(app.t("isBleeding"), bleeding) { bleeding = it }
    Across(top = true) { Field(app.t("pulseOpt"), pulse, { pulse = it }, keys = Keys.Number, max = 3, modifier = Modifier.weight(1f)); Field(app.t("spo2Opt"), spo2, { spo2 = it }, keys = Keys.Number, max = 3, modifier = Modifier.weight(1f)) }; Field(app.t("noteOpt"), note, { note = it }, max = 200); Problem(d)
    Btn(app.t("sendWord"), icon = "ahead", full = true, busy = d.busy != null, on = awake != null && breathing != null) { d.run("trip.state", obj("id" to id, "awake" to awake, "breathing" to breathing, "bleeding" to bleeding, "pulse" to pulse.toLongOrNull(), "spo2" to spo2.toLongOrNull(), "note" to note), app.t("told")) { done() } }
}
