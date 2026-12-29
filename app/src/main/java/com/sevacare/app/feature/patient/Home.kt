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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import com.sevacare.app.feature.insurance.AskCard

/** The first screen for patients and attenders: what happens now, the way home, and anything that needs them. */
@Composable
fun Home() {
    val app = LocalApp.current; val got = load("home", app.ofPatient); val d = doer(); var book by remember { mutableStateOf<String?>(null) }; var move by remember { mutableStateOf<Row?>(null) }; val wide = wideScreen
    Page(top = {
        val find = app.t("findDoctor")
        Row((if (wide) Modifier.widthIn(max = 420.dp) else Modifier).fillMaxWidth().heightIn(min = 52.dp).lift(CARD).clip(CARD).clickable(role = Role.Button) { book = "" }.padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Icon("search", 20.dp, C.ink2); T(find, color = C.ink2) }
        got.row?.let { x -> Box(Modifier.padding(top = 4.dp)) { Now(x) { book = "" } } }
    }, dip = 150.dp) { Show(got) { x -> val visit = x.row("visit"); val access = x.row("access"); val claim = x.row("claim"); val doctors = app.info?.rows("doctors") ?: emptyList()
        Stack(20) {
            Services(access?.yes("pay") == true, access?.yes("medical") == true) { book = "" }
            if (doctors.isNotEmpty()) Stack(12) { T(app.t("ourDoctors"), size = S.lead, w = 6, heading = true); Doctors(doctors) { book = it } }
            Columns({ if (visit != null) Section(app.t("journey")) { JourneyLine(x.rows("steps")) } }, {
                if (claim?.get("ask") != null && access?.yes("pay") == true) AskCard(app.pid, claim.s("ask"), claim.texts("askKinds"))
                x.row("operation")?.let { o -> Section(app.t("operation")) { Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) { Box(Modifier.width(8.dp).fillMaxHeight().background(if (o["status"] == "done") C.hair else C.sun, CARD)); Column { o["name"]?.let { T(it, w = 6) }; T(when (o["status"]) { "planned" -> app.t("opPlanned", "x" to dayTime(o.n("startAt"))); "running" -> app.t("opRunning", "x" to clockTime(o.n("startAt")), "y" to o["minutes"]); else -> app.t("opDone", "x" to dayTime(o.n("endedAt"))) }) } } } }
                claim?.get("query")?.let { Notice("The insurer has a question: $it. Our insurance desk is replying", Tone.Warn, "shield") }
                x.row("note")?.let { n -> Section(app.t("fromDoctor")) { Across(top = true) { Face(n.s("by"), 44.dp); Grow(4) { T(n.s("text"), size = S.lead); Small("${n["by"]}, ${dayTime(n.n("at"))}") } } } }
                x.row("money")?.let { m -> Section(app.t("bill")) { Amount(app.t("total"), rupees(m.n("total"))); if (m["status"] != "none") Amount(app.t("insurancePays"), rupees(m.n("insurer"))); Amount(app.t("toPay"), rupees(m.n("due").coerceAtLeast(0)), true); Btn(app.t("seeBill"), Look.Plain) { app.go("bill") } } }
                x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Section(app.t("help")) { it.forEach { t -> HelpState(t) } } }
                x.rows("upcoming").takeIf { it.isNotEmpty() }?.let { list -> Section(app.t("upcoming")) { list.forEach { u -> val who = u.row("doctor")?.s("name") ?: ""; Card { Across { Face(who, 46.dp); Grow { T(who, w = 6); Muted("${dateLabel(u.s("date"))}. ${app.t("token")} ${u["token"]}") } }; Wrap { Btn(app.t("changeDay"), Look.Quiet) { move = u }; Sure(app.t("cancel"), app.t("cancel") + "?", Look.Quiet, busy = d.busy != null) { d.run("visit.cancel", obj("visitId" to u.id), "Booking cancelled") } } } }; Problem(d) } }
            })
            if (visit != null) Btn(app.t("bookVisit"), Look.Quiet, "calendar") { book = "" }
        }
    } }
    book?.let { who -> Sheet(app.t("bookVisit"), { book = null }) { Book(app.pid, start = who.ifEmpty { null }) { book = null } } }
    move?.let { Sheet(app.t("changeDay"), { move = null }) { Book(app.pid, it) { move = null } } }
}

private class Service(val key: String, val icon: String, val color: Color, val shown: Boolean, val go: () -> Unit)
/** Eight ways in, made of what this person may see. */
@Composable
private fun Services(pay: Boolean, medical: Boolean, book: () -> Unit) {
    val app = LocalApp.current; fun to(key: String, id: String? = null) = { app.go(key, id) }
    val all = listOf(
        Service("bookVisit", "calendar", C.brand, true, book), Service("payBill", "bill", C.green, pay, to("bill")), Service("reportsWord", "lab", C.violet, medical, to("care")), Service("medicines", "pill", C.pink, medical, to("care")),
        Service("sinceBirth", "care", C.insurer, medical, to("care", "life")), Service("nurse", "bell", C.red, true, to("help")), Service("cover", "shield", C.teal, pay && app.has("insurance"), to("bill")), Service("food", "food", C.gold, true, to("help")), Service("wheelchair", "wheelchair", C.slate, true, to("help")), Service("family", "family", C.sea, true, to("family")),
    ).filter { it.shown }.take(8)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { all.chunked(if (roomy) 8 else 4).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { row.forEach { x -> Column(Modifier.weight(1f).clip(CARD).clickable(role = Role.Button, onClick = x.go).padding(vertical = 2.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Tile(x.icon, x.color, true); Small(app.t(x.key), color = C.ink, w = 5, align = TextAlign.Center) } } } } }
}
/** The hospital's doctors, to move through sideways. */
@Composable
fun Doctors(list: List<Row>, book: (String) -> Unit) {
    val app = LocalApp.current; val pad = 16.dp
    // The row runs to the edges of the screen, so it is clear that there is more.
    Row(Modifier.layout { m, c -> val more = pad.roundToPx() * 2; val p = m.measure(c.copy(minWidth = c.maxWidth + more, maxWidth = c.maxWidth + more)); layout(c.maxWidth, p.height) { p.place(-more / 2, 0) } }.horizontalScroll(rememberScrollState()).padding(horizontal = pad).padding(top = 2.dp, bottom = 14.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        list.forEach { x -> val name = x.s("name"); Column(Modifier.width(158.dp).fillMaxHeight().lift().padding(10.dp)) {
            Box(Modifier.fillMaxWidth().height(116.dp).clip(CONTROL).background(C.sky), Alignment.BottomCenter) { Face(name, 112.dp, true) }
            T(name, Modifier.padding(top = 8.dp), w = 6, lines = 1); Small(x["dept"] ?: x.s("title"), lines = 1); Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
            Btn(app.t("book"), Look.Plain, full = true, a11y = "${app.t("book")} $name") { book(x.id) }
        } }
    }
}

/** The one thing to know right now, at the top of the screen. */
@Composable
private fun Now(x: Row, book: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val visit = x.row("visit"); val queue = x.row("queue"); val pay = x.row("access")?.yes("pay") == true; val money = x.row("money"); val steps = x.rows("steps"); val name = x.row("patient")?.s("name") ?: app.hat?.name ?: ""
    // The family's own turn comes first, then whatever has a clock running.
    val active = steps.filter { it["status"] == "active" }; val step = active.find { it["holder"] == "family" } ?: active.find { it.n("limit_min") > 0 } ?: active.firstOrNull()
    val limit = step?.n("limit_min") ?: 0; val min = step?.num("started_at")?.let { since(it) } ?: 0; val over = if (limit > 0) min - limit else -1
    val state = when { visit == null -> "none"; visit["gate"] != null -> "gate"; queue != null -> "queue"; step?.get("holder") == "family" -> "pay"; step != null && step["key"] != "care" && limit > 0 -> "wait"; else -> "care" }
    val title = when (state) { "none" -> app.t("noVisit"); "gate" -> app.t("goHome"); "pay" -> app.t("yourTurn"); "wait" -> "${app.t("waitingOn")}: ${app.t("h_${step!!["holder"]}")}"; "queue" -> if (visit!!["status"] == "booked") app.t("checkInDesk") else if (queue!!.n("ahead") > 0) app.t("ahead", "x" to queue["ahead"], "y" to queue["minutes"]) else app.t("next"); else -> app.t("underCare") }
    val where = join(visit?.get("place"), visit?.row("doctor")?.get("name")); val done = steps.count { it["status"] == "done" }
    Card {
        Across { Face(name, 50.dp); Grow { T(name, w = 6); if (where.isNotEmpty()) Small(where) }; if (steps.isNotEmpty()) Tag(app.t("stepOf", "x" to minOf(steps.size, done + 1), "y" to steps.size), Tone.Warn) }
        T(title, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, S.title, 6, heading = true)
        if (steps.isNotEmpty()) Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, Arrangement.spacedBy(4.dp)) { repeat(steps.size) { i -> Box(Modifier.weight(1f).height(8.dp).background(if (i < done) C.brand else if (i < done + active.size) C.sun else C.hair, CARD)) } }
        when (state) {
            "none" -> Btn(app.t("bookVisit"), icon = "calendar", press = book)
            "gate" -> Panel { Wrap(12) { T(visit!!.s("gate").toList().joinToString(" "), size = S.huge, w = 8, color = C.brand); T(app.t("gateCode"), Modifier.widthIn(max = 220.dp)) } }
            "queue" -> Panel { Beside(14) { Muted(app.t("token")); T(visit!!.s("token"), size = S.huge, w = 8, color = C.brand) } }
            "pay" -> if (pay && money != null) Btn(app.t("payNow", "x" to rupees(money.n("due"))), Look.Line, full = true) { app.go("bill") }
            "wait" -> {
                T(app.t(stepWord(step!!.s("key"))), w = 5)
                Meter(min.toFloat() / limit, if (over > 0) C.bad else C.brand, label = app.t(stepWord(step.s("key"))))
                Ends { Muted(app.span(min) + " " + if (over > 0) "(${app.t("late", "x" to app.span(over))})" else app.t("ofLimit", "x" to app.span(limit))); if (min >= 10) Btn(app.t("remind"), icon = "bell", busy = d.busy != null) { d.run("help.nudge", obj("stepId" to step.id), app.t("reminded")) } }
                Problem(d)
            }
        }
    }
}
