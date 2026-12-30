package com.sevacare.app.feature.work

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

private val SHIFT = mapOf("morning" to "Morning", "evening" to "Evening", "night" to "Night", "off" to "Day off")
private val LEAVE = mapOf("asked" to "Waiting", "approved" to "Approved", "declined" to "Declined", "cancelled" to "Cancelled")

/** Duty, shifts, leave and payslips for the person who is signed in. */
@Composable
fun MyWork() {
    val app = LocalApp.current; val got = load("my.work"); val pay = load("pay.mine"); val d = doer(); var open by remember { mutableStateOf<String?>(null) }; var slip by remember { mutableStateOf<Row?>(null) }
    Page(app.t("myWork"), kick = app.me?.s("name"), sub = got.row?.let { r -> r.num("onSince")?.let { app.t("onDutySince", "x" to clockTime(it)) } ?: app.t("notOnDuty") }) { Show(got) { x -> val since = x.num("onSince"); val now = x.s("today"); val shifts = x.rows("shifts"); val leaves = x.rows("leaves"); val hours = x.row("hours")
        Panel(if (since != null) C.goodSoft else C.floor) { T(if (since != null) app.t("onDutySince", "x" to clockTime(since)) else app.t("notOnDuty"), size = S.title, w = 6, heading = true); shifts.find { it["day"] == now }?.let { T(join(SHIFT[it["shift"]], it["area"])) }; Btn(app.t(if (since != null) "endDuty" else "startDuty"), if (since != null) Look.Plain else Look.Line, "clock", d.busy == "duty.toggle") { d.run("duty.toggle") }; if (x.n("worked") > 0) Small(app.t("workedMonth", "x" to app.span(x.n("worked")))) }
        if (open == null) Problem(d)
        Section(app.t("nextShifts")) { if (shifts.isEmpty()) Muted(app.t("noShifts")); Rows(shifts) { s -> Item { T(dateLabel(s.s("day")), Modifier.weight(1f), w = if (s["day"] == now) 6 else 4); T(join(SHIFT[s["shift"]], s["area"]), color = if (s["shift"] == "off") C.ink2 else C.ink) } } }
        if (hours != null) Section("Outpatient hours", { Btn("Change", Look.Quiet, a11y = "Change outpatient hours") { open = "hours" } }) { T(hoursLine(hours)); Small("Patients can only book inside these hours, and not while you are on leave.") }
        Section(app.t("timeOff"), { Btn(app.t("askLeave"), Look.Quiet, "plus") { d.error = null; open = "leave" } }) { if (leaves.isEmpty()) Muted(app.t("noLeave")); Rows(leaves) { l -> val s = l["status"]; Ends(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { T("${dateLabel(l.s("from_day"))} to ${dateLabel(l.s("to_day"))}"); Beside { Tag(LEAVE[s] ?: "", if (s == "approved") Tone.Good else if (s == "asked") Tone.Warn else Tone.Plain); if (s in listOf("asked", "approved") && l.s("to_day") >= now) Sure("Cancel", "Yes, cancel it", Look.Quiet, a11y = "Cancel leave from ${dateLabel(l.s("from_day"))}") { d.run("leave.cancel", obj("id" to l.id), "Leave cancelled") } } } } }
        if (pay.rows.isNotEmpty()) Section("Payslips") { Rows(pay.rows) { p -> Item({ slip = p }) { T(monthName(p.s("month")), Modifier.weight(1f), w = 5); T(rupees(p.n("net"))); Icon("right", 18.dp, C.ink2) } } }
        if (open == "hours" && hours != null) Sheet("Outpatient hours", { open = null }) { HoursForm(hours) { open = null } }
    } }
    if (open == "leave") Sheet(app.t("askLeave"), { open = null }) { var from by typing(); var to by typing(); var reason by typing()
        DateField("First day", from, { from = it; if (to < it) to = it }, min = today()); DateField("Last day", to, { to = it }, min = from.ifEmpty { today() }); Field("Reason (optional)", reason, { reason = it }); Send(d, "Send", from.isNotEmpty()) { d.run("leave.ask", obj("from" to from, "to" to to.ifEmpty { from }, "reason" to reason), "Leave asked for") { open = null } } }
    slip?.let { p -> Sheet("Payslip, ${monthName(p.s("month"))}", { slip = null }) { Show(load("payslip.page", obj("id" to p.id))) { Printer(it.s("title"), it.s("html")) } } }
}
/** When a doctor sees outpatients. Patients can book only inside these hours. */
@Composable
fun HoursForm(h: Row, doctorId: String? = null, done: () -> Unit) {
    val d = doer(); var days by remember { mutableStateOf(h.texts("days").ifEmpty { listOf("1", "2", "3", "4", "5", "6") }) }; var from by typing(h["from"] ?: "09:00"); var to by typing(h["to"] ?: "13:00"); var slot by typing(h["slot"] ?: "10")
    Checks("Days", WEEK, days) { days = it }; TimeField("From", from, { from = it }); TimeField("To", to, { to = it }); Field("Minutes for each patient", slot, { slot = it }, keys = Keys.Number, max = 3); Send(d, "Save hours") { d.run("doctor.hours", some("id" to doctorId, "days" to days.map { it.toInt() }, "from" to from, "to" to to, "slot" to (slot.toIntOrNull() ?: 0)), "Hours saved") { done() } }
}
