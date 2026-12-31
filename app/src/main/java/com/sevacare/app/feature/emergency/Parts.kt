package com.sevacare.app.feature.emergency

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup

val URGENT_NEEDS = listOf("chest", "breath", "faint", "accident", "stroke", "burn", "snake", "birth", "other")
val KINDS_OF_CAR = listOf("transport" to "ambulance", "basic" to "care", "icu" to "doctor")

/** Always first and always the same: a phone call to the government's ambulance. It works even when nothing else here does. */
@Composable
fun Call108() {
    val app = LocalApp.current; val context = LocalContext.current
    Column(Modifier.fillMaxWidth().lift(ROUND, true).clip(ROUND).background(C.bad).padding(CARD_PAD), Arrangement.spacedBy(14.dp)) { OnWall {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { T(app.t("dangerNow"), size = 18.sp, heading = true); T(app.t("about108"), size = S.small, color = Color.White) }
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(30.dp)).background(Color.White).clickable(role = Role.Button) { dial(context, "108") }.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon("phone", 22.dp, C.bad); T(app.t("call108"), size = 17.sp, w = 6, color = C.bad) }
    } }
}
/** What to do with your hands until help comes. */
@Composable
fun FirstAid(need: String? = null) {
    val app = LocalApp.current; var open by typing()
    Section(app.t("untilThen")) {
        if (need != null) { T(app.t("e_$need"), w = 6); Lead(app.t("fa_$need")) }
        else Rows(URGENT_NEEDS) { n -> Column { Item({ open = if (open == n) "" else n }) { T(app.t("e_$n"), Modifier.weight(1f), w = 6); Icon("right", 18.dp, C.ink2, Modifier.rotate(if (open == n) 90f else 0f)) }; if (open == n) T(app.t("fa_$n"), Modifier.padding(start = 16.dp, end = 24.dp, bottom = 16.dp)) } }
    }
}
/** The nearest hospitals first, each with a number to call. With `choose` one of them can be picked. */
@Composable
fun Near(near: Row, choose: ((String) -> Unit)? = null, value: String? = null) {
    val app = LocalApp.current; val context = LocalContext.current; val best = near["best"]; val picked = value ?: best
    Section(app.t("nearYou")) { Column(if (choose != null) Modifier.selectableGroup() else Modifier, Arrangement.spacedBy(8.dp)) { near.rows("hospitals").forEach { h -> val on = choose != null && picked == h.id; val free = h.n("free") > 0
        Row(Modifier.fillMaxWidth().clip(CARD).background(if (on) C.mintSoft else well).then(if (on) Modifier.border(2.dp, C.brand, CARD) else Modifier).then(if (choose != null) Modifier.selectable(on, free, Role.RadioButton) { choose(h.id) } else Modifier).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Tile(if (on) "check" else "home", lit = on)
            Grow(4) { T(h.s("name"), w = 6); Small(h["km"]?.let { app.t("kmAway", "x" to it, "y" to h.s("minutes")) } ?: h.s("address"))
                Wrap(6) { if (h.id == best && h["km"] != null) Tag(app.t("nearestOne"), Tone.Good); Tag(if (h.yes("quiet")) app.t("quiet") else if (free) app.t("ambFree", "x" to h.n("free")) else app.t("ambNone"), if (free) Tone.Good else Tone.Warn); if (h.n("icu") > 0) Tag(app.t("icuFree", "x" to h.n("icu"))) } }
            h["phone"]?.let { p -> IconBtn("phone", "${app.t("callIt")} ${h["name"]}", C.brand, Modifier.background(Color.White, CARD)) { dial(context, p) } }
        } } } }
}
private val STAGES = listOf("asked", "sent", "going", "there", "moving")
/** One ambulance on its way, as the family sees it: what is happening now, how long, and whom to call. */
@Composable
fun TripCard(x: Row) {
    val app = LocalApp.current; val context = LocalContext.current; val d = doer(); val status = x.s("status"); val at = STAGES.indexOf(status); val left = minutesTo(x, Clock.now)
    Ticket(gap = 12) {
        Across { T(x.num("whenAt")?.let { app.t("a_booked", "x" to dayTime(it)) } ?: x.s("hospital"), Modifier.weight(1f), S.small, 6, C.onBrand); if (x.yes("urgent") && status != "asked") Tag(app.t("live"), Tone.Lime) }
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { T(if (status == "asked") app.t("a_asked", "x" to x.s("hospital")) else app.t("a_$status"), size = 22.sp, heading = true) }
        left?.let { T(if (it <= 1) app.t("anyMinute") else app.t("aboutMin", "x" to it), size = 29.sp, w = 8) }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, Arrangement.spacedBy(4.dp)) { STAGES.indices.forEach { i -> Box(Modifier.weight(1f).height(8.dp).background(if (i < at) C.sun else if (i == at) C.coral else C.brandDark, PILL)) } }
        CutLine()
        T(join(x["name"], x["need"]?.let { app.t("e_$it") }), w = 6); x["address"]?.let { Small("${app.t(if (x["way"] == "in") "toHospital" else "toHome")}: $it") }
        x["vehicle"]?.let { v -> Across { Tile("ambulance"); Grow { T(v, w = 6); Small(join(x["driver"], x["kind"]?.let { app.t("v_$it") })) } } }
        if (x["ready"] != null && x["way"] == "in") Across { Icon("check", 20.dp, C.sun); T(app.t("teamReady", "x" to x.s("ready")), w = 6) }
        if (x.yes("slow")) { Notice(app.t("slow108")); Btn(app.t("call108"), icon = "phone", full = true) { dial(context, "108") } }
        Problem(d)
        Wrap { x["driverPhone"]?.let { p -> Btn(app.t("callDriver"), icon = "phone") { dial(context, p) } }; x["hospitalPhone"]?.let { p -> Btn(app.t("callHospital"), Look.Plain, "phone") { dial(context, p) } }
            if (status != "moving") Sure(app.t("cancelAmb"), app.t("sureCancel"), Look.Quiet, busy = d.busy != null) { d.run("ambulance.cancel", obj("id" to x.id), app.t("a_cancelled")) } }
    }
}
