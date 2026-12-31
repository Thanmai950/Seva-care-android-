package com.sevacare.app.feature.patient

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import com.sevacare.app.feature.tests.TestCard
import com.sevacare.app.feature.insurance.AskCard

/** The first screen for patients and attenders: what happens now, the way home, and anything that needs them. */
@Composable
fun Home() {
    val app = LocalApp.current; val got = load("home", app.ofPatient); val d = doer(); var book by remember { mutableStateOf(false) }; var move by remember { mutableStateOf<Row?>(null) }
    val meds = load("care", app.ofPatient.takeIf { app.hat?.type == "patient" || app.hat?.canMedical == true }).row?.rows("medicines")?.take(5) ?: emptyList()
    Page(deep = true, top = got.row?.let { x -> { Now(x) } }) { Show(got) { x -> val visit = x.row("visit"); val claim = x.row("claim"); val pay = x.row("access")?.yes("pay") == true
        Columns({
            visit?.row("doctor")?.let { who -> Card { Across { Face(who.s("name"), lit = true); Grow { T(who.s("name"), w = 6); Small(join(who["dept"], visit["place"])) }; if (visit["status"] == "booked") Tag("${app.t("token")} ${visit["token"]}", Tone.Good) } } }
            if (claim?.get("ask") != null && pay) AskCard(app.pid, claim.s("ask"), claim.texts("askKinds"))
            x.rows("tests").takeIf { it.isNotEmpty() }?.let { list -> Section(app.t("testsTitle")) { list.forEach { TestCard(it, true) } } }
            if (meds.isNotEmpty()) Section(app.t("todayMeds")) { Rows(meds) { m -> Item { Tile("pill"); Grow { T(m.s("name"), w = 5); Small(times(m.row("details")!!)) }; m.num("next")?.let { Tag(clockTime(it), icon = "clock") } } } }
            x.rows("upcoming").takeIf { it.isNotEmpty() }?.let { list -> Section(app.t("upcoming")) { Rows(list) { u -> Ends(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { Column { T(u.row("doctor")?.s("name") ?: "", w = 6); Small("${dateLabel(u.s("date"))}. ${app.t("token")} ${u["token"]}") }
                Beside { Btn(app.t("changeDay"), Look.Quiet) { move = u }; Sure(app.t("cancel"), app.t("cancel") + "?", Look.Quiet, busy = d.busy != null) { d.run("visit.cancel", obj("visitId" to u.id), "Booking cancelled") } } } }; Problem(d) } }
            Btn(app.t("bookVisit"), Look.Line, "calendar", full = true) { book = true }
        }, {
            x.row("operation")?.let { o -> Section(app.t("operation")) { Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(14.dp)) { Box(Modifier.width(6.dp).fillMaxHeight().background(if (o["status"] == "done") C.hair else C.sun, CARD)); Column { o["name"]?.let { T(it, w = 6) }; T(when (o["status"]) { "planned" -> app.t("opPlanned", "x" to dayTime(o.n("startAt"))); "running" -> app.t("opRunning", "x" to clockTime(o.n("startAt")), "y" to o["minutes"]); else -> app.t("opDone", "x" to dayTime(o.n("endedAt"))) }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } } } }
            claim?.get("query")?.let { Notice("The insurer has a question: $it. Our insurance desk is replying", Tone.Warn, "shield") }
            x.row("note")?.let { n -> Section(app.t("fromDoctor")) { Panel { T(n.s("text"), size = S.lead); Small("${n["by"]}, ${dayTime(n.n("at"))}") } } }
            x.row("money")?.let { m -> Section(app.t("bill")) { Amount(app.t("total"), rupees(m.n("total"))); if (m["status"] != "none") Amount(app.t("insurancePays"), rupees(m.n("insurer"))); Amount(app.t("toPay"), rupees(m.n("due").coerceAtLeast(0)), true); Btn(app.t("seeBill"), Look.Plain) { app.go("bill") } } }
            x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Section(app.t("help")) { it.forEach { t -> HelpState(t) } } }
            x.rows("steps").takeIf { it.isNotEmpty() }?.let { Section(app.t("journey")) { JourneyLine(it) } }
        })
    } }
    if (book) Sheet(app.t("bookVisit"), { book = false }) { Book(app.pid) { book = false } }
    move?.let { Sheet(app.t("changeDay"), { move = null }) { Book(app.pid, it) { move = null } } }
}

/** The one thing to know right now, on the green head of the home screen. */
@Composable
private fun Now(x: Row) {
    val app = LocalApp.current; val d = doer(); val visit = x.row("visit"); val queue = x.row("queue"); val steps = x.rows("steps"); val patient = x.row("patient"); val money = x.row("money")
    // The family's own turn comes first, then whatever has a clock running.
    val active = steps.filter { it["status"] == "active" }; val step = active.find { it["holder"] == "family" } ?: active.find { it.n("limit_min") > 0 } ?: active.firstOrNull()
    val limit = step?.n("limit_min") ?: 0; val min = step?.num("started_at")?.let { since(it) } ?: 0; val over = if (limit > 0) min - limit else -1
    val state = when { visit == null -> "none"; visit["gate"] != null -> "gate"; queue != null -> "queue"; step?.get("holder") == "family" -> "pay"; step != null && step["key"] != "care" && limit > 0 -> "wait"; else -> "care" }
    val title = when (state) { "none" -> app.t("noVisit"); "gate" -> app.t("goHome"); "pay" -> app.t("yourTurn"); "wait" -> "${app.t("waitingOn")}: ${app.t("h_${step!!["holder"]}")}"; "queue" -> if (visit!!["status"] == "booked") app.t("checkInDesk") else if (queue!!.n("ahead") > 0) app.t("ahead", "x" to queue["ahead"], "y" to queue["minutes"]) else app.t("next"); else -> app.t("underCare") }
    val line = when (state) { "queue" -> title; "gate" -> app.t("gateCode"); "none" -> patient?.s("uhid") ?: ""; "wait" -> "${app.t(stepWord(step!!.s("key")))}. ${app.span(min)} " + if (over > 0) "(${app.t("late", "x" to app.span(over))})" else app.t("ofLimit", "x" to app.span(limit)); else -> step?.let { app.t(stepWord(it.s("key"))) } ?: patient?.s("name") ?: "" }
    val done = steps.count { it["status"] == "done" }; val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Column(Modifier.fillMaxWidth().heightIn(min = 176.dp).padding(top = 14.dp), Arrangement.spacedBy(4.dp, Alignment.Bottom)) {
        when (state) {
            "queue" -> { Kick(join(app.t("yourToken"), visit!!["place"]), title = true); T(visit.s("token"), size = 72.sp, w = 8) }
            "gate" -> { Kick(title, live, true); T(visit!!.s("gate").toList().joinToString(" "), size = 50.sp, w = 8) }
            else -> { Kick(join(visit?.get("place"), visit?.row("doctor")?.get("name")).ifEmpty { patient?.s("name") ?: "" }); T(title, live, if (title.length > 22) 26.sp else 32.sp, heading = true) }
        }
        T(line, color = C.onBrand)
        if (steps.isNotEmpty()) Across(Modifier.padding(top = 10.dp)) {
            Row(Modifier.weight(1f).widthIn(max = 240.dp).clearAndSetSemantics {}, Arrangement.spacedBy(4.dp)) { repeat(steps.size) { i -> Box(Modifier.weight(1f).height(8.dp).background(if (i < done) C.sun else if (i < done + active.size) C.coral else C.brandDark, CARD)) } }
            Small(app.t("stepOf", "x" to minOf(steps.size, done + 1), "y" to steps.size))
        }
        if (state == "pay" && x.row("access")?.yes("pay") == true && money != null) Btn(app.t("payNow", "x" to rupees(money.n("due"))), modifier = Modifier.padding(top = 10.dp)) { app.go("bill") }
        if (state == "wait" && min >= 10) Btn(app.t("remind"), icon = "bell", busy = d.busy != null, modifier = Modifier.padding(top = 10.dp)) { d.run("help.nudge", obj("stepId" to step!!.id), app.t("reminded")) }
        Problem(d)
    }
}
