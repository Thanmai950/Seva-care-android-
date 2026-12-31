package com.sevacare.app.feature.tests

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
import androidx.compose.ui.unit.sp

private class Stage(val key: String, val name: String, val list: List<Row>)
/** Stages of the work: beside each other on a big screen, one at a time on a phone. */
@Composable
private fun Stages(label: String, all: List<Stage>, at: String, change: (String) -> Unit, item: @Composable (Row) -> Unit) { val room = LocalRoom.current; val n = if (room >= 1100.dp) all.size else if (room >= 700.dp) 2 else 1
    @Composable fun lane(s: Stage, m: Modifier = Modifier, title: Boolean) = Column(m, Arrangement.spacedBy(12.dp)) { if (title) T("${s.name}  ${s.list.size}", size = 15.sp, w = 6, heading = true); s.list.forEach { item(it) }; if (s.list.isEmpty()) Empty("Nothing here") }
    if (n == 1) { Stack(16) { Segments(label, all.map { it.key to "${it.name}\n${it.list.size}" }, at) { change(it) }; all.find { it.key == at }?.let { lane(it, title = false) } } }
    else CompositionLocalProvider(LocalRoom provides room / n) { Stack(16) { all.chunked(n).forEach { line -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) { line.forEach { lane(it, Modifier.weight(1f), true) }; repeat(n - line.size) { Spacer(Modifier.weight(1f)) } } } } }
}
/** One piece of work: what, for whom, and why. The buttons come from the page that shows it. */
@Composable
private fun TestRow(o: Row, limit: Long, act: @Composable ColumnScope.() -> Unit) { val p = o.row("patient")!!; val status = o["status"]; val hot = (o.yes("urgent") || o.yes("critical")) && status != "done"; val bed = o.row("bed")
    Card(C.coral, hot) {
        Wrap { if (o.yes("urgent")) Tag("Urgent", Tone.Bad, "alert"); if (o.yes("critical")) Tag("Dangerous", Tone.Bad, "alert") else if (o.yes("flagged")) Tag(if (o["kind"] == "scan") "Not normal" else "Outside usual range", Tone.Warn, "alert"); val plan = o.num("plan_at")
            if (plan != null && status == "open") Tag(dayTime(plan), if (plan < Clock.now) Tone.Bad else Tone.Good, "calendar") else if (status == "done") Tag(whenShort(o.n("done_at")), Tone.Good, "check") else Wait(o.n(when (status) { "check" -> "entered_at"; "taken" -> "taken_at"; else -> "created_at" }), limit); o["sample_no"]?.let { T(it, w = 6) } }
        Column { Lead(o.s("name")); T(p.s("name"), w = 5); Small(join(o["years"]?.let { "$it years" }, p["sex"], if (bed != null) "${bed["ward"]} ${bed["number"]}" else "outpatient")); join(o["doctor"], o["reason"]).takeIf { it.isNotEmpty() }?.let { Small(it) } }
        o["back"]?.let { Notice(it, Tone.Warn) }; act()
    }
}
private fun limit(o: Row) = if (o.yes("urgent")) 20L else 60L
@Composable private fun TubeLabel(o: Row, close: () -> Unit) = Sheet("Write this on the tube", close) { Box(Modifier.fillMaxWidth().background(C.goodSoft, CARD).padding(CARD_PAD), Alignment.Center) { T(o.s("sample_no"), size = 27.sp, w = 8) }; T(join(o["name"], o.row("patient")?.get("name"))); Btn("Done", full = true, press = close) }

/** The lab's work and the scan room's work, from the order to the signed report. A small hospital's lab does both. */
@Composable
fun TestRoom() { val app = LocalApp.current; val lab = app.role == "lab"; val got = load("tests.list"); val d = doer(); var at by typing("open"); var job by remember { mutableStateOf<Pair<String, Row>?>(null) }; var tube by remember { mutableStateOf<Row?>(null) }; val all = got.row?.rows("orders") ?: emptyList(); fun by(s: String) = all.filter { it["status"] == s }
    val checked = got.row?.row("checked"); val mine = by("open") + by("taken"); val late = mine.count { val plan = it.num("plan_at"); if (it["status"] == "open" && plan != null) plan < Clock.now else since(it.n(if (it["status"] == "taken") "taken_at" else "created_at")) > limit(it) }
    fun go(what: String, o: Row) { d.error = null; job = what to o }
    Page(if (lab) "Tests" else "Scans", big = if (got.row != null) "${mine.size}" else null, sub = if (lab) "waiting for a sample or a result" else "waiting for a scan or its pictures", alert = if (late > 0) "$late late" else null) { Show(got) { Problem(d)
        val stages = listOfNotNull(Stage("open", if (lab) "To collect" else "To scan", by("open")), Stage("taken", if (lab) "In the lab" else "Add pictures", by("taken")), Stage("check", "To be signed", by("check")).takeIf { s -> s.list.isNotEmpty() || checked?.json?.keys?.any { k -> checked.yes(k) } == true }, Stage("done", "Finished", by("done")))
        Stages("Stage", stages, at, { at = it }) { o -> val whom = "${o["name"]} for ${o.row("patient")?.get("name")}"; val scan = o["kind"] == "scan"; TestRow(o, limit(o)) { Wrap { when (o["status"]) {
            "open" -> if (scan) { Btn("Start", icon = "scan", busy = d.busy == o.id, a11y = "Start: $whom") { if (o.rows("questions").isNotEmpty()) go("start", o) else d.run("scan.start", obj("id" to o.id), "Started", o.id) { go("work", o) } }; val t = if (o.num("plan_at") != null) "Change time" else "Give a time"; Btn(t, Look.Plain, "clock", a11y = "$t: $whom") { go("plan", o) } }
                else Btn("Sample taken", icon = "lab", busy = d.busy == o.id, a11y = "Sample taken: $whom") { d.run("order.take", obj("id" to o.id), tag = o.id) { tube = o.with("sample_no" to it.row()?.get("sample_no")) } }
            "taken" -> if (scan) Btn(if (o.n("pictures") > 0) "Pictures, ${o["pictures"]}" else "Add pictures", icon = "camera", a11y = "Add pictures: $whom") { go("work", o) } else { Btn("Enter values", a11y = "Enter values: $whom") { go("values", o) }; Btn("Cannot use it", Look.Quiet, a11y = "Cannot use it: $whom") { go("refuse", o) } }
            else -> { Btn("Open report", Look.Plain, "file", a11y = "Open report: $whom") { go("report", o) }; if (o["status"] == "check" && !scan) Btn("Change values", Look.Quiet, a11y = "Change values: $whom") { go("values", o) } }
        } } } }
    } }
    job?.let { (what, o) -> val close = { job = null }; val name = o.s("name")
        if (what == "report") ReportSheet(o.id, name, close) else Sheet(mapOf("values" to "Enter values", "refuse" to "Cannot use it", "plan" to "Time for the scan", "start" to "Before the scan", "work" to "Pictures")[what] + ": $name", close, wide = what == "values" || what == "work") { when (what) { "values" -> EnterValues(o.id) { close() }; "refuse" -> Refuse(o.id) { close() }; "plan" -> PlanScan(o) { close() }; "start" -> Safety(o) { go("work", o) }; else -> ScanWork(o.id, checked?.yes("scan") == true) { close() } } } }
    tube?.let { TubeLabel(it) { tube = null } }
}
/** Blood and urine to collect at the bedside, ward by ward. */
@Composable
fun Samples() { val got = load("samples.list"); val d = doer(); var tube by remember { mutableStateOf<Row?>(null) }; val all = got.row?.rows("samples")
    Page("Samples", big = all?.size?.toString(), sub = "to collect in the wards") { Show(got) { Problem(d); if (all.isNullOrEmpty()) Empty("No samples to collect") else all.groupBy { it.row("bed")?.get("ward") ?: "On the way" }.forEach { (ward, list) -> Stack(12) { T(ward, size = 15.sp, w = 6, heading = true); Tiles(list, 300.dp) { o -> val form = o.row("form"); TestRow(o, limit(o)) { form?.get("sample")?.let { Small(it + if (form["prep"] == "fasting") ". Only if nothing was eaten for 8 to 12 hours" else "", w = 5) }
        Btn("Sample taken", icon = "lab", busy = d.busy == o.id, a11y = "Sample taken: ${o["name"]} for ${o.row("patient")?.get("name")}") { d.run("order.take", obj("id" to o.id), tag = o.id) { tube = o.with("sample_no" to it.row()?.get("sample_no")) } } } } } } } }
    tube?.let { TubeLabel(it) { tube = null } }
}
/** A doctor's reports: the ones to sign, new results for their patients, and what is still being done. Dangerous ones first. */
@Composable
fun Results() { val got = load("reports.mine"); val x = got.row; val signs = x?.texts("signs") ?: emptyList(); var chosen by remember { mutableStateOf<String?>(null) }; var open by remember { mutableStateOf<Row?>(null) }; val first = if (signs.isNotEmpty()) "toSign" else "fresh"
    val danger = x?.let { (it.rows("toSign") + it.rows("fresh")).filter { o -> o.yes("critical") }.distinctBy { o -> o.id }.size } ?: 0
    Page("Reports", big = x?.rows(first)?.size?.toString(), sub = if (first == "toSign") "waiting for your signature" else "new results to read", alert = if (danger > 0) "$danger dangerous" else null) { Show(got) { r ->
        Stages("Which reports", listOfNotNull(Stage("toSign", "To sign", r.rows("toSign")).takeIf { signs.isNotEmpty() }, Stage("fresh", "New results", r.rows("fresh")), Stage("waiting", "Being done", r.rows("waiting"))), chosen ?: first, { chosen = it }) { o -> val mine = o["status"] == "check" && o["kind"] in signs; TestRow(o, if (o.yes("urgent")) 20 else 120) {
            if (o["status"] == "done") o["result"]?.let { Small(it, color = C.ink, lines = 3) }; if (o["status"] == "open" || o["status"] == "taken") Small(if (o["status"] == "open") "Not started yet" else if (o["kind"] == "scan") "Scan started" else "In the lab", w = 5)
            else { val t = if (mine) "Read and sign" else "Open report"; Btn(t, if (mine) Look.Main else Look.Plain, "file", a11y = "$t: ${o["name"]} for ${o.row("patient")?.get("name")}") { open = o } } } }
    } }
    open?.let { ReportSheet(it.id, it.s("name")) { open = null } }
}

private val PREP = listOf("none" to "Nothing", "fasting" to "Empty stomach", "full_bladder" to "Full bladder", "no_metal" to "No metal")
private val CELLS = listOf("name" to "What is measured", "unit" to "Unit", "low" to "Usual from", "high" to "Usual to")
private val MORE = listOf("flow" to "Women, from", "fhigh" to "Women, to", "clow" to "Dangerous at or below", "chigh" to "Dangerous at or above")
private fun text(n: Double?) = n?.let { java.math.BigDecimal(it.toString()).stripTrailingZeros().toPlainString() } ?: ""
/** What each blood test measures and what is usual on this hospital's own machines. */
@Composable
fun Ranges() { val got = load("forms.list"); var q by typing(); var item by remember { mutableStateOf<Row?>(null) }; val labs = got.rows.filter { it["category"] == "lab" }
    Page("Test ranges", big = if (got.data != null) "${labs.count { it.row("form")?.yes("confirmed") != true }}" else null, sub = "tests your lab has not confirmed yet") { ShowList(got) { Notice("The ranges are starting values for adults. Compare each one with the paper that came with your machine, then save it.", Tone.Plain, "lab"); Search(q, { q = it }, "Find a test")
        Tiles(labs.filter { x -> matches(q, x["label"], *x.row("form")!!.rows("measures").map { it["name"] }.toTypedArray()) }, 300.dp) { x -> val f = x.row("form")!!; Card(press = { item = x }) { T(x.s("label"), w = 6); if (f.yes("confirmed")) Tag("Confirmed", Tone.Good, "check") else Tag("Not confirmed", Tone.Warn); Small(f.rows("measures").joinToString(", ") { "${it["name"]} ${rangeText(it.dec("low"), it.dec("high"), it["usual"])}" }.ifEmpty { "Written as text" }) } }
    } }
    item?.let { x -> Sheet(x.s("label"), { item = null }, wide = true) { RangeForm(x) { item = null } } }
}
@Composable
private fun RangeForm(x: Row, done: () -> Unit) { val d = doer(); val f = x.row("form")!!; var sample by typing(f.s("sample")); var prep by typing(f["prep"] ?: "none"); val lines = remember { mutableStateListOf<Map<String, String>>().apply { f.rows("measures").forEach { m -> val w = (m.json["female"] as? kotlinx.serialization.json.JsonArray)?.map { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toDoubleOrNull() }
        add(mapOf("key" to m.s("key"), "name" to m.s("name"), "unit" to m.s("unit"), "low" to text(m.dec("low")), "high" to text(m.dec("high")), "flow" to text(w?.get(0)), "fhigh" to text(w?.get(1)), "clow" to text(m.dec("critLow")), "chigh" to text(m.dec("critHigh")), "usual" to m.s("usual"))) } } }
    Field("Sample", sample, { sample = it }, "Blood, urine or swab", max = 40); Pick("What the patient does before", PREP, prep) { prep = it }; val n = if (LocalRoom.current >= 620.dp) 4 else 2
    lines.forEachIndexed { i, m -> var more by remember { mutableStateOf(false) }
        @Composable fun cells(list: List<Option>) = list.chunked(n).forEach { line -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { line.forEach { (k, label) -> Field(label, m[k] ?: "", { lines[i] = m + (k to it) }, keys = if (k == "name" || k == "unit") Keys.Text else Keys.Decimal, max = if (k == "name") 60 else 20, modifier = Modifier.weight(1f)) } } }
        Panel { cells(CELLS); if (more) { cells(MORE); Field("Or a usual word", m["usual"] ?: "", { lines[i] = m + ("usual" to it) }, "For tests without a number, such as Negative", max = 40) }; Wrap { Btn(if (more) "Less" else "Women, danger and words", Look.Quiet) { more = !more }; Sure("Remove", "Yes, remove it", Look.Quiet, a11y = "Remove ${m["name"]}") { lines.removeAt(i) } } } }
    Btn("Add a value", Look.Plain, "plus") { lines.add(mapOf("name" to "", "unit" to "")) }
    Send(d, "Confirm these ranges") { d.run("form.save", obj("id" to x.id, "sample" to sample.ifBlank { null }, "prep" to prep, "measures" to lines.map { m -> fun n(k: String) = m[k]?.toDoubleOrNull()
        some("key" to m["key"]?.ifEmpty { null }, "name" to m["name"], "unit" to m["unit"], "usual" to m["usual"]?.ifBlank { null }, "female" to if (n("flow") != null || n("fhigh") != null) listOf(n("flow"), n("fhigh")) else null).let { Row(it).with("low" to n("low"), "high" to n("high"), "critLow" to n("clow"), "critHigh" to n("chigh")).json } }), "Confirmed") { done() } }
}
