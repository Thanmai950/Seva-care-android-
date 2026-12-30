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
import com.sevacare.app.feature.life.Life
import com.sevacare.app.feature.insurance.Papers
import java.util.Locale

/** The patient's own record: medicines, readings, notes, tests and papers to print. */
@Composable
fun Care(part: String? = null) {
    val app = LocalApp.current; val tabs = @Composable { Segments(app.t("care"), listOf("now" to app.t("nowCare"), "life" to app.t("sinceBirth")), if (part == "life") "life" else "now") { app.go("care", it.takeIf { x -> x == "life" }) } }
    if (part == "life") return Page(app.t("lifeTitle"), narrow = true, kick = app.t("nowAndBirth"), sub = app.hat?.name) { tabs(); Life(app.pid) }
    val got = load("care", app.ofPatient)
    Page(app.t("care"), kick = app.t("nowAndBirth"), sub = join(app.hat?.name, got.row?.get("blood")), aside = { Btn(app.t("shareRecord"), icon = "lock") { app.go("care", "life") } }) { tabs(); Show(got) { x ->
        val now = x.row("current"); val visits = (listOfNotNull(now) + x.rows("visits").filter { it.id != now?.id }).take(8); val v = x.rows("vitals").firstOrNull(); val allergies = x.texts("allergies")
        if (allergies.isNotEmpty()) Notice("Allergic to ${allergies.joinToString(", ")}. Every doctor and nurse here can see this")
        Columns({
            Section(app.t("medicines")) { val list = x.rows("medicines"); if (list.isEmpty()) Muted("No medicines right now"); Rows(list) { m -> val i = m.row("details")!!; Item { Tile("pill"); Grow { T(m.s("name"), w = 6); Muted(times(i) + (if (i["food"] == "before") ", before food" else if (i["food"] == "after") ", after food" else "") + ", ${i["days"]} days" + if (i.yes("outside")) ". Buy from any pharmacy" else "") }; m.num("next")?.let { Tag(clockTime(it), icon = "clock") } } } }
            if (v != null) Section("Latest readings") { Reads { v["sys"]?.let { add("Blood pressure", "$it/${v["dia"]}") }; v["pulse"]?.let { add("Pulse", it) }; v["spo2"]?.let { add("Oxygen", "$it%") }; v.dec("temp")?.let { add("Temperature", "%.1f °C".format(Locale.ENGLISH, it)) } }; Small(dayTime(v.n("created_at"))) }
            Section("Old reports") { Muted("Add photos of earlier reports so your doctor can see them."); Papers(app.pid, listOf("old_report")) }
        }, {
            if (visits.isNotEmpty()) Section(app.t("myPapers")) { Rows(visits) { a -> val day = dateLabel(a.s("date")); Ends(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { T(day, w = 5); Wrap { PaperButton(a.id, "doctor", app.t("doctorPaper"), Look.Quiet, "${app.t("doctorPaper")}, $day"); PaperButton(a.id, "reports", app.t("testPaper"), Look.Quiet, "${app.t("testPaper")}, $day") } } } }
            x.rows("notes").takeIf { it.isNotEmpty() }?.let { Section(app.t("fromDoctor")) { it.forEach { n -> Panel { T(n.s("text")); Small("${n["by"]}, ${dayTime(n.n("at"))}") } } } }
            Section(app.t("tests")) { val list = x.rows("reports"); if (list.isEmpty()) Muted("No tests yet"); Rows(list) { r -> Stack(8, Modifier.padding(16.dp)) {
                Across { T(r.s("name"), Modifier.weight(1f), w = 6); if (r.yes("outside")) Tag("Get this done outside") else if (r["status"] == "done") { if (r.yes("flagged")) Tag("Outside usual range", Tone.Warn, "alert") else Tag("Ready", Tone.Good) } else Tag(if (r["status"] == "open") "Ordered" else "In the lab", icon = "clock") }
                r["plain"]?.let { T(it) }; r["result"]?.let { Small(it) }; Small(dayName(r.n("at")), color = C.ink3)
            } } }
        })
    } }
}
/** The hours of a medicine, the way people say them. */
fun times(d: Row) = d.texts("times").joinToString(", ") { clockTime(java.time.OffsetDateTime.parse("2026-01-01T$it:00+05:30").toInstant().toEpochMilli()) }
