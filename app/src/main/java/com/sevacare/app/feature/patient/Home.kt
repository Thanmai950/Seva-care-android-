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
import com.sevacare.app.feature.insurance.AskCard

/** The first screen for patients and attenders: what happens now, the way home, and anything that needs them. */
@Composable
fun Home() {
    val app = LocalApp.current; val got = load("home", app.ofPatient); val d = doer(); var book by remember { mutableStateOf(false) }; var move by remember { mutableStateOf<Row?>(null) }
    Show(got) { x -> val visit = x.row("visit"); val access = x.row("access"); val claim = x.row("claim")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Now(x) { book = true }
            Column(Modifier.widthIn(max = 1200.dp).padding(16.dp).padding(bottom = 40.dp), Arrangement.spacedBy(24.dp)) {
                Columns({ if (visit != null) Section(app.t("journey")) { JourneyLine(x.rows("steps")) } else Empty(app.t("noVisit"), "calendar") }, {
                    if (claim?.get("ask") != null && access?.yes("pay") == true) AskCard(app.pid, claim.s("ask"), claim.texts("askKinds"))
                    x.row("operation")?.let { o -> Section(app.t("operation")) { Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) { Box(Modifier.width(10.dp).fillMaxHeight().background(if (o["status"] == "done") C.hair else C.line)); Column { o["name"]?.let { T(it, w = 6) }; T(when (o["status"]) { "planned" -> app.t("opPlanned", "x" to dayTime(o.n("startAt"))); "running" -> app.t("opRunning", "x" to clockTime(o.n("startAt")), "y" to o["minutes"]); else -> app.t("opDone", "x" to dayTime(o.n("endedAt"))) }) } } } }
                    claim?.get("query")?.let { Notice("The insurer has a question: $it. Our insurance desk is replying", Tone.Warn, "shield") }
                    x.row("note")?.let { n -> Section(app.t("fromDoctor")) { Panel { T(n.s("text"), size = S.lead); Small("${n["by"]}, ${dayTime(n.n("at"))}") } } }
                    x.row("money")?.let { m -> Section(app.t("bill")) { Amount(app.t("total"), rupees(m.n("total"))); if (m["status"] != "none") Amount(app.t("insurancePays"), rupees(m.n("insurer"))); Amount(app.t("toPay"), rupees(m.n("due").coerceAtLeast(0)), true); Btn(app.t("seeBill"), Look.Plain) { app.go("bill") } } }
                    x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Section(app.t("help")) { it.forEach { t -> HelpState(t) } } }
                    x.rows("upcoming").takeIf { it.isNotEmpty() }?.let { list -> Section(app.t("upcoming")) { list.forEach { u -> Card { T(u.row("doctor")?.s("name") ?: "", w = 6); Muted("${dateLabel(u.s("date"))}. ${app.t("token")} ${u["token"]}"); Wrap { Btn(app.t("changeDay"), Look.Quiet) { move = u }; Sure(app.t("cancel"), app.t("cancel") + "?", Look.Quiet, busy = d.busy != null) { d.run("visit.cancel", obj("visitId" to u.id), "Booking cancelled") } } } }; Problem(d) } }
                })
                if (visit != null) Btn(app.t("bookVisit"), Look.Quiet, "calendar") { book = true }
            }
        }
    }
    if (book) Sheet(app.t("bookVisit"), { book = false }) { Book(app.pid) { book = false } }
    move?.let { Sheet(app.t("changeDay"), { move = null }) { Book(app.pid, it) { move = null } } }
}

/** The one thing to know right now, at the top of the screen. */
@Composable
private fun Now(x: Row, book: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val visit = x.row("visit"); val queue = x.row("queue"); val pay = x.row("access")?.yes("pay") == true; val money = x.row("money")
    // The family's own turn comes first, then whatever has a clock running.
    val active = x.rows("steps").filter { it["status"] == "active" }; val step = active.find { it["holder"] == "family" } ?: active.find { it.n("limit_min") > 0 } ?: active.firstOrNull()
    val limit = step?.n("limit_min") ?: 0; val min = step?.num("started_at")?.let { since(it) } ?: 0; val over = if (limit > 0) min - limit else -1
    val state = when { visit == null -> "none"; visit["gate"] != null -> "gate"; queue != null -> "queue"; step?.get("holder") == "family" -> "pay"; step != null && step["key"] != "care" && limit > 0 -> "wait"; else -> "care" }
    val title = when (state) { "none" -> app.t("noVisit"); "gate" -> app.t("goHome"); "pay" -> app.t("yourTurn"); "wait" -> "${app.t("waitingOn")}: ${app.t("h_${step!!["holder"]}")}"; "queue" -> if (visit!!["status"] == "booked") app.t("checkInDesk") else if (queue!!.n("ahead") > 0) app.t("ahead", "x" to queue["ahead"], "y" to queue["minutes"]) else app.t("next"); else -> app.t("underCare") }
    val where = join(x.row("patient")?.get("name").takeIf { app.hat?.type == "attender" }, visit?.get("place"), visit?.row("doctor")?.get("name"))
    Column(Modifier.fillMaxWidth().background(C.plum).padding(horizontal = if (roomy) 32.dp else 16.dp).padding(top = 16.dp, bottom = 24.dp), Arrangement.spacedBy(12.dp)) {
        if (where.isNotEmpty()) T(where, color = C.plumSoft)
        T(title, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, S.head, 6, Color.White, heading = true)
        when (state) {
            "none" -> Btn(app.t("bookVisit"), Look.Line, press = book)
            "gate" -> Wrap(12) { T(visit!!.s("gate").toList().joinToString(" "), size = S.huge, w = 6, color = C.line); T(app.t("gateCode"), Modifier.widthIn(max = 220.dp), color = Color.White) }
            "queue" -> Beside(12) { T(app.t("token"), color = C.plumSoft); T(visit!!.s("token"), size = S.huge, w = 6, color = C.line) }
            "pay" -> if (pay && money != null) Btn(app.t("payNow", "x" to rupees(money.n("due"))), Look.Line) { app.go("bill") }
            "wait" -> {
                T(app.t(stepWord(step!!.s("key"))), color = Color.White)
                Meter(min.toFloat() / limit, if (over > 0) Color(0xFFFF9A8F) else C.line, Color(0xFF6B4563), Modifier.widthIn(max = 460.dp), app.t(stepWord(step.s("key"))))
                Wrap(12) { T(app.span(min) + " " + if (over > 0) "(${app.t("late", "x" to app.span(over))})" else app.t("ofLimit", "x" to app.span(limit)), color = Color.White); if (min >= 10) Btn(app.t("remind"), Look.Plain, "bell", d.busy != null, dark = true) { d.run("help.nudge", obj("stepId" to step.id), app.t("reminded")) } }
                d.error?.let { T(it, color = Color(0xFFFFC9C3)) }
            }
        }
    }
}
