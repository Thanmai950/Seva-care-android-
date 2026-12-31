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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import com.sevacare.app.feature.tests.TestCard
import com.sevacare.app.feature.insurance.AskCard

/** The pages a phone has no room for in its bar. */
@Composable fun ways(): List<Tab> { val app = LocalApp.current; return tabsFor(app.hat, app.info) { app.t(it) }.filter { it.key in listOf("bill", "help", "family") } }

/** The first screen for patients and attenders: what happens now, what they can do, and anything that needs them. */
@Composable
fun Home() {
    val app = LocalApp.current; val got = load("home", app.ofPatient); val d = doer(); var move by remember { mutableStateOf<Row?>(null) }
    val care = load("care", app.ofPatient.takeIf { app.hat?.type == "patient" || app.hat?.canMedical == true }).row; val meds = care?.rows("medicines")?.take(5) ?: emptyList()
    Page { Show(got) { x -> val visit = x.row("visit"); val claim = x.row("claim"); val pay = x.row("access")?.yes("pay") == true; val money = x.row("money"); val owes = pay && (money?.n("due") ?: 0) > 0
        Column(Modifier.padding(start = 4.dp), Arrangement.spacedBy(8.dp)) { T(app.t("namaste", "x" to app.me?.s("name")), size = if (wideScreen) 32.sp else 27.sp, heading = true)
            Box(Modifier.background(C.deep, PILL).padding(horizontal = 12.dp, vertical = 4.dp)) { Small(if (app.hat?.type == "patient") join(x.row("patient")?.get("uhid"), dateLabel(today())) else app.t("careOf", "x" to x.row("patient")?.get("name")), w = 5) } }
        val help = @Composable { word: String, under: String, icon: String, fore: Color, back: Color, m: Modifier, press: () -> Unit -> Column(m.clip(BOX).background(back).clickable(role = Role.Button, onClick = press).padding(14.dp), Arrangement.spacedBy(4.dp)) { Icon(icon, 26.dp, fore); T(app.t(word), size = 16.sp, w = 6, color = fore); Small(app.t(under), color = fore) } }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { help("sos", "sosSub", "ambulance", C.bad, C.badTile, Modifier.weight(1f).fillMaxHeight()) { app.go("emergency") }; help("bookLater", "bookLaterSub", "calendar", C.brand, C.mint, Modifier.weight(1f).fillMaxHeight()) { app.go("emergency", "book") } }
        val book = @Composable { m: Modifier, tall: Boolean -> Tall(m, tall, app.t("bookVisit"), app.t("bookSub")) { app.go("book") } }
        val reports = @Composable { m: Modifier -> Way(m, "lab", app.t("myReports"), app.t("testsTitle")) { app.go("care") } }
        val pills = @Composable { m: Modifier -> Way(m, "pill", app.t("medicines"), if (care == null) "" else if (meds.isNotEmpty()) app.t("medsToday", "x" to meds.size) else app.t("noneNow")) { app.go("care") } }
        val owe = @Composable { if (owes) Ends(Modifier.clip(BOX).background(C.owe).padding(16.dp)) { Row(Modifier.weight(1f, false).widthIn(min = 180.dp).padding(end = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Tile("bill", red = true); Column { T("${app.t("billDue")} ${rupees(money!!.n("due"))}", w = 6, color = DEBT); Small("${app.t("total")} ${rupees(money.n("total"))}" + if (money["status"] != "none") ". ${app.t("insurancePays")} ${rupees(money.n("insurer"))}" else "", color = DEBT) } }; Btn(app.t("seeBill"), Look.Pay) { app.go("bill") } } }
        val medical = x.row("access")?.yes("medical") == true
        if (LocalRoom.current >= 700.dp) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) { Column(Modifier.weight(1f)) { Now(x) }; Column(Modifier.weight(1.3f), Arrangement.spacedBy(16.dp)) { book(Modifier.fillMaxWidth().heightIn(min = 118.dp), true); if (medical) Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) { reports(Modifier.weight(1f).fillMaxHeight()); pills(Modifier.weight(1f).fillMaxHeight()) }; owe() } }
        else { Now(x); if (medical) Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { book(Modifier.weight(1f).fillMaxHeight(), true); Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) { reports(Modifier.fillMaxWidth()); pills(Modifier.fillMaxWidth()) } } else book(Modifier.fillMaxWidth(), false); owe() }
        if (!wideScreen) Tiles(ways(), 90.dp, 12, fill = true) { w -> Column(Modifier.lift(BOX).clip(BOX).background(Color.White).clickable(role = Role.Button) { app.go(w.key) }.padding(horizontal = 8.dp, vertical = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Tile(w.icon, red = w.key == "help" && visit != null); T(w.label, w = 6, align = TextAlign.Center) } }
        Columns({
            if (claim?.get("ask") != null && pay) AskCard(app.pid, claim.s("ask"), claim.texts("askKinds"))
            claim?.get("query")?.let { Notice("The insurer has a question: $it. Our insurance desk is replying", Tone.Warn, "shield") }
            x.rows("tests").takeIf { it.isNotEmpty() }?.let { list -> Section(app.t("testsTitle")) { list.forEach { TestCard(it, true) } } }
            if (meds.isNotEmpty()) Section(app.t("todayMeds")) { Rows(meds) { m -> Item { Tile("pill"); Grow { T(m.s("name"), w = 5); Small(times(m.row("details")!!)) }; m.num("next")?.let { Tag(clockTime(it), icon = "clock") } } } }
            x.rows("upcoming").takeIf { it.isNotEmpty() }?.let { list -> Section(app.t("upcoming")) { Rows(list) { u -> Ends(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { Column { T(u.row("doctor")?.s("name") ?: "", w = 6); Small("${dateLabel(u.s("date"))}. ${app.t("token")} ${u["token"]}") }
                Beside { Btn(app.t("changeDay"), Look.Quiet) { move = u }; Sure(app.t("cancel"), app.t("cancel") + "?", Look.Quiet, busy = d.busy != null) { d.run("visit.cancel", obj("visitId" to u.id), "Booking cancelled") } } } }; Problem(d) } }
        }, {
            x.row("operation")?.let { o -> Section(app.t("operation")) { Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(14.dp)) { Box(Modifier.width(6.dp).fillMaxHeight().background(if (o["status"] == "done") C.hair else C.coral, CARD)); Column { o["name"]?.let { T(it, w = 6) }; T(when (o["status"]) { "planned" -> app.t("opPlanned", "x" to dayTime(o.n("startAt"))); "running" -> app.t("opRunning", "x" to clockTime(o.n("startAt")), "y" to o["minutes"]); else -> app.t("opDone", "x" to dayTime(o.n("endedAt"))) }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } } } }
            x.row("note")?.let { n -> Section(app.t("fromDoctor")) { Panel { T(n.s("text"), size = S.lead); Small("${n["by"]}, ${dayTime(n.n("at"))}") } } }
            x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Section(app.t("help")) { it.forEach { t -> HelpState(t) } } }
            x.rows("steps").takeIf { it.isNotEmpty() }?.let { Section(app.t("journey")) { JourneyLine(it) } }
        })
    } }
    move?.let { Sheet(app.t("changeDay"), { move = null }) { Book(app.pid, it) { move = null } } }
}
private val BOX = RoundedCornerShape(20.dp); private val DEBT = Color(0xFF5C1300)
/** The mint card that starts a booking. */
@Composable private fun Tall(m: Modifier, tall: Boolean, title: String, under: String, press: () -> Unit) { val body = m.lift(BOX).clip(BOX).background(C.mintSoft).clickable(role = Role.Button, onClick = press).padding(16.dp); val icon = @Composable { Tile("doctor", true) }; val words = @Composable { Column { T(title, size = 19.sp, w = 6, color = C.brandDark); Small(under, color = C.brandDark) } }
    if (tall) Column(body, Arrangement.SpaceBetween) { icon(); Spacer(Modifier.height(16.dp)); words() } else Row(body, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { icon(); words() } }
@Composable private fun Way(m: Modifier, icon: String, title: String, under: String, press: () -> Unit) = Row(m.lift(BOX).clip(BOX).background(Color.White).clickable(role = Role.Button, onClick = press).padding(14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Tile(icon); Grow { T(title, size = 14.sp, w = 6); if (under.isNotEmpty()) Small(under) } }

/** The emerald ticket on the home screen: the one thing to know right now. */
@Composable
private fun Now(x: Row) {
    val app = LocalApp.current; val d = doer(); var code by remember { mutableStateOf(false) }; val visit = x.row("visit"); val queue = x.row("queue"); val steps = x.rows("steps"); val patient = x.row("patient"); val money = x.row("money")
    // The family's own turn comes first, then whatever has a clock running.
    val active = steps.filter { it["status"] == "active" }; val step = active.find { it["holder"] == "family" } ?: active.find { it.n("limit_min") > 0 } ?: active.firstOrNull()
    val limit = step?.n("limit_min") ?: 0; val min = step?.num("started_at")?.let { since(it) } ?: 0; val over = if (limit > 0) min - limit else -1
    val state = when { visit == null -> "none"; visit["gate"] != null -> "gate"; queue != null -> "queue"; step?.get("holder") == "family" -> "pay"; step != null && step["key"] != "care" && limit > 0 -> "wait"; else -> "care" }
    val title = when (state) { "none" -> app.t("noVisit"); "gate" -> app.t("goHome"); "pay" -> app.t("yourTurn"); "wait" -> "${app.t("waitingOn")}: ${app.t("h_${step!!["holder"]}")}"; "queue" -> if (visit!!["status"] == "booked") app.t("checkInDesk") else if (queue!!.n("ahead") > 0) app.t("ahead", "x" to queue["ahead"], "y" to queue["minutes"]) else app.t("next"); else -> app.t("underCare") }
    val line = when (state) { "queue" -> title; "gate" -> app.t("gateCode"); "none" -> ""; "wait" -> "${app.t(stepWord(step!!.s("key")))}. ${app.span(min)} " + if (over > 0) "(${app.t("late", "x" to app.span(over))})" else app.t("ofLimit", "x" to app.span(limit)); else -> step?.let { app.t(stepWord(it.s("key"))) } ?: patient?.s("name") ?: "" }
    val done = steps.count { it["status"] == "done" }; val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Ticket {
        Across(top = true) { Grow(4) { when (state) {
            "queue" -> { T(join(app.t("yourToken"), visit!!["place"]), size = 13.sp, w = 5, color = C.onBrand); Beside(12) { T(visit.s("token"), size = 46.sp, w = 8); if (visit["status"] != "booked") Tag(app.t("live"), Tone.Lime) } }
            "gate" -> { T(title, live, 13.sp, 5, C.onBrand); T(visit!!.s("gate").toList().joinToString(" "), size = 42.sp, w = 8) }
            else -> { T(visit?.s("place")?.ifEmpty { null } ?: app.t("nextVisit"), size = 13.sp, w = 5, color = C.onBrand); T(title, live, 25.sp, heading = true) }
        } }; IconBtn("scan", app.t("showCode"), modifier = Modifier.background(well, CircleShape)) { code = true } }
        visit?.row("doctor")?.let { who -> Across { Face(who.s("name"), 50.dp); Grow { Lead(who.s("name")); Small(who.s("dept")) } } }
        if (line.isNotEmpty() || steps.isNotEmpty()) CutLine()
        if (line.isNotEmpty() || steps.isNotEmpty()) Across { T(line, Modifier.weight(1f), w = 5); if (steps.isNotEmpty()) Small(app.t("stepOf", "x" to minOf(steps.size, done + 1), "y" to steps.size)) }
        if (steps.isNotEmpty()) Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, Arrangement.spacedBy(4.dp)) { repeat(steps.size) { i -> Box(Modifier.weight(1f).height(8.dp).background(if (i < done) C.sun else if (i < done + active.size) C.coral else C.brandDark, CARD)) } }
        if (state == "pay" && x.row("access")?.yes("pay") == true && money != null) Btn(app.t("payNow", "x" to rupees(money.n("due")))) { app.go("bill") }
        if (state == "wait" && min >= 10) Btn(app.t("remind"), icon = "bell", busy = d.busy != null) { d.run("help.nudge", obj("stepId" to step!!.id), app.t("reminded")) }
        if (state == "none") Btn(app.t("bookVisit"), icon = "calendar") { app.go("book") }
        Problem(d)
    }
    if (code) MyCode { code = false }
}
/** The patient's hospital number, large enough for a desk to scan or read. */
@Composable
fun MyCode(close: () -> Unit) { val app = LocalApp.current
    Sheet(app.t("showCode"), close) { Show(load("home", app.ofPatient)) { x -> val p = x.row("patient")!!
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { Qr(p.s("uhid"), 230.dp); Column(horizontalAlignment = Alignment.CenterHorizontally) { T(p.s("name"), size = S.title, w = 6); T(p.s("uhid"), size = S.lead) }; Muted(app.t("myCodeHint"), Modifier.widthIn(max = 320.dp), TextAlign.Center) } } }
}
