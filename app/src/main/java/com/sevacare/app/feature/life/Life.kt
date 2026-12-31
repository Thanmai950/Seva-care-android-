package com.sevacare.app.feature.life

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
import com.sevacare.app.feature.tests.ReportSheet
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.sevacare.app.feature.insurance.photos

private val LOOKS = mapOf("birth" to "family", "vaccine" to "shield", "visit" to "doctor", "stay" to "bed", "operation" to "theatre", "test" to "lab", "medicine" to "pill", "paper" to "file")
private val SETS = listOf("everything" to emptyList(), "visitsWord" to listOf("visit", "stay", "operation"), "tests" to listOf("test"), "vaccines" to listOf("vaccine", "birth"), "medicines" to listOf("medicine"), "papersWord" to listOf("paper"))

/** A life in order, newest first, with the hospital named on every line. */
@Composable
fun Timeline(items: List<Row>, edit: Boolean = false, photo: (String) -> Unit = {}, remove: (String) -> Unit = {}) {
    val app = LocalApp.current; var set by typing("everything"); var report by remember { mutableStateOf<Row?>(null) }; report?.let { ReportSheet(it.id, it.s("title")) { report = null } }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(), Arrangement.spacedBy(8.dp)) { SETS.filter { (_, k) -> k.isEmpty() || items.any { it["kind"] in k } }.forEach { (k, _) -> Chip(app.t(k), k == set, true, Role.RadioButton) { set = k } } }
    val kinds = SETS.first { it.first == set }.second; val list = items.filter { kinds.isEmpty() || it["kind"] in kinds }
    if (list.isEmpty()) Empty(app.t("noRecords"), "file")
    list.groupBy { it.s("day").take(4) }.forEach { (year, all) -> Column(Modifier.fillMaxWidth()) {
        T(year, Modifier.padding(top = 8.dp, bottom = 12.dp), S.lead, 6, heading = true)
        all.forEachIndexed { i, x -> val look = LOOKS[x["kind"]] ?: "file"; val here = x.yes("here"); val name = x.s("title")
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(44.dp).fillMaxHeight(), Alignment.TopCenter) { Box(Modifier.width(3.dp).then(if (i == all.lastIndex) Modifier.height(24.dp) else Modifier.fillMaxHeight()).background(C.hair)); Box(Modifier.size(42.dp).background(if (i == 0) C.brand else C.deep, CircleShape), Alignment.Center) { Icon(look, 20.dp, if (i == 0) C.sun else C.brand) } }
                Column(Modifier.weight(1f).padding(bottom = 14.dp).background(well, CARD).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(3.dp)) {
                    T(name, w = 6); x["detail"]?.let { T(it) }; Small(join(app.t("k_${x["kind"]}"), fullDate(x.s("day")), x["doctor"]))
                    Beside(6) { Icon("home", 14.dp, if (here) C.brandDark else C.ink2); Small(x.s("place"), color = if (here) C.brandDark else C.ink2, w = 5) }
                    if (x.yes("flagged")) Tag(app.t(if (x.yes("scan")) "scanTag" else "outsideTag"), Tone.Warn, "alert")
                    if (x["sentBy"] != null) Tag(app.t("sentBy"), Tone.Good, "check")
                    if (edit && here && x["kind"] == "test") Btn(app.t("openReport"), Look.Quiet, "file", a11y = "${app.t("openReport")}, $name") { report = x }
                    if (x["photoId"] != null || (edit && !here)) Wrap { x["photoId"]?.let { p -> Btn("View", Look.Quiet, "camera", a11y = "View $name") { photo(p) } }; if (edit && !here) Sure("Remove", "Yes, remove it", Look.Quiet, a11y = "Remove $name") { remove(x.id) } }
                }
            }
        }
    } }
}

/** The whole record of one person, for the family and for a doctor treating them. */
@Composable
fun Life(patientId: String) {
    val app = LocalApp.current; val got = load("life.list", obj("patientId" to patientId)); val d = doer(); var open by remember { mutableStateOf<String?>(null) }; var view by remember { mutableStateOf<Row?>(null) }
    Show(got) { x -> val p = x.row("patient")!!; Stack(16) {
        Card { Across { Face(p.s("name"), 58.dp); Grow { T(p.s("name"), size = S.lead, w = 6); Small(app.t("lifeHint", "x" to x["places"])) } }
            Wrap { p["dob"]?.let { Tag(fullDate(it), icon = "calendar") }; p["blood"]?.let { Tag(it, Tone.Bad, "blood") }; p.texts("allergies").forEach { Tag("Allergic to $it", Tone.Warn, "alert") } }
            Wrap { if (x.yes("canBring")) Btn(app.t("bringRecord"), Look.Plain, "home") { open = "bring" }; if (x.yes("canAdd")) Btn(app.t("addRecord"), Look.Plain, "plus") { open = "add" }; if (x.yes("canShare")) Btn(app.t("shareRecord"), icon = "lock") { open = "share" } } }
        Problem(d)
        Card { Timeline(x.rows("items"), x.yes("canShare"), { id -> app.launch { try { view = app.call("docs.get", obj("id" to id)).row() } catch (e: ApiError) { d.error = e.message } } }) { d.run("life.remove", obj("id" to it), "Removed") } }
    } }
    when (open) { "add" -> Sheet(app.t("addRecord"), { open = null }) { AddRecord(patientId) { open = null } }; "bring" -> Sheet(app.t("bringRecord"), { open = null }) { BringRecord(patientId) { open = null } }; "share" -> Sheet(app.t("shareRecord"), { open = null }) { ShareRecord(patientId) } }
    view?.let { v -> Sheet("Document", { view = null }) { val image = remember(v) { picture(v.s("data")) }; if (image != null) Image(image.asImageBitmap(), "Photo of the paper", Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.Fit) else Notice("This paper could not be shown") } }
}

/** Something that happened at another hospital, typed in or photographed. */
@Composable
private fun AddRecord(patientId: String, done: () -> Unit) {
    val app = LocalApp.current; val context = LocalContext.current; val d = doer(); var kind by remember { mutableStateOf<String?>(null) }; var title by typing(); var day by typing(); var place by typing(); var doctor by typing(); var detail by typing(); var photo by remember { mutableStateOf<String?>(null) }
    val source = photos({ d.error = it }) { uri -> app.launch { val p = shrink(context, uri); if (p != null) photo = p else d.error = "This file could not be read as a photo. Choose another one" } }
    Pick("What was it?", listOf("visit", "stay", "operation", "test", "vaccine", "medicine", "birth", "paper").map { it to app.t("k_$it") }, kind) { kind = it }
    Field("Name", title, { title = it }, "For example, Typhoid vaccine or Blood sugar test", max = 120); DateField("Date", day, { day = it }, "If you are not sure, choose the closest day", max = today(), typed = true); Field("Hospital or clinic", place, { place = it }, max = 120); Field("Doctor (optional)", doctor, { doctor = it }, max = 80); Field("Details (optional)", detail, { detail = it }, many = true, max = 1000)
    Panel { T(if (photo != null) "Photo added" else "Photo of the paper (optional)", w = 5); Wrap { Btn("Take a photo", Look.Plain, "camera", press = source.take); Btn("Choose a photo", Look.Plain, "file", press = source.pick) } }
    Send(d, "Save", kind != null && title.isNotBlank() && day.isNotEmpty() && place.isNotBlank()) { d.run("life.add", some("patientId" to patientId, "kind" to kind, "title" to title, "day" to day, "place" to place, "doctor" to doctor.ifBlank { null }, "detail" to detail.ifBlank { null }, "photo" to photo?.let { obj("mime" to "image/jpeg", "data" to it) }), "Added to the record") { done() } }
}

/** Copies the record that another hospital holds, with the code the patient got there. */
@Composable
private fun BringRecord(patientId: String, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val got = load("life.others", obj()); var from by remember { mutableStateOf<String?>(null) }; var code by typing(); var made by remember { mutableStateOf<Row?>(null) }
    made?.let { m ->
        Panel { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Tile("check"); T(if (m.n("added") > 0) app.t("brought", "x" to m["added"]) else app.t("broughtNone"), size = S.lead, w = 6, align = TextAlign.Center); Muted(m.s("from"), align = TextAlign.Center); m.texts("allergies").forEach { Tag("Allergic to $it", Tone.Warn, "alert") } } }
        return Btn(app.t("gotIt"), full = true, press = done)
    }
    Show(got) { x -> Stack(16) {
        Across(top = true) { Tile("home"); T(app.t("bringWhy"), Modifier.weight(1f)) }
        Pick(app.t("whichHospital"), x.rows("hospitals").map { it.id to it.s("name") }, from) { from = it }
        Field(app.t("theirCode"), code, { code = it }, x["sampleCode"]?.let { app.t("sampleCodeHint", "x" to it) }, keys = Keys.Capitals, max = 13)
        Send(d, app.t("bringNow"), from != null && code.isNotBlank()) { d.run("life.bring", obj("patientId" to patientId, "hospitalId" to from, "code" to code)) { made = it.row() } }
    } }
}

/** The patient's yes: for whom, for how long, and who has looked since. */
@Composable
private fun ShareRecord(patientId: String) {
    val app = LocalApp.current; val d = doer(); val got = load("life.shares", obj("patientId" to patientId)); var to by typing(); var hours by typing("24"); var made by remember { mutableStateOf<Row?>(null) }
    made?.let { m ->
        Panel { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { T(m.s("code"), size = S.head, w = 8, color = C.brandDark, align = TextAlign.Center); T(app.t("codeHint", "x" to if (app.server == Session.SAMPLE) "SevaCare" else app.server.substringAfter("://") + "/record"), align = TextAlign.Center); Muted(app.t("canSee", "x" to dayTime(m.n("until"))), align = TextAlign.Center) } }
        return Btn(app.t("gotIt"), full = true) { made = null }
    }
    Across(top = true) { Tile("lock"); T(app.t("shareWhy"), Modifier.weight(1f)) }
    Field(app.t("shareTo"), to, { to = it }, max = 80); Pick(app.t("howLong"), listOf("1" to "1 ${app.t("hour")}", "24" to "24 ${app.t("hour")}", "168" to "7 ${app.t("days")}"), hours) { hours = it }
    Send(d, app.t("makeCode"), to.isNotBlank()) { d.run("life.share", obj("patientId" to patientId, "hours" to hours.toInt(), "for" to to)) { made = it.row(); to = "" } }
    Rows(got.rows) { s -> val on = s.yes("on"); Stack(8, Modifier.padding(16.dp)) {
        Across { Grow { T(s.s("to"), w = 6); Small(if (on) app.t("canSee", "x" to dayTime(s.n("until"))) else app.t("shareEnded")) }; if (on) Btn(app.t("stopNow"), Look.Danger, busy = d.busy == s.id, a11y = "${app.t("stopNow")}, ${s["to"]}") { d.run("life.stop", obj("id" to s.id), tag = s.id) } }
        val opens = s.rows("opens"); if (opens.isEmpty()) Small(app.t("notOpened")); opens.forEach { Small("${app.t("openedBy", "x" to it["by"])}, ${dayTime(it.n("at"))}", color = C.ink) }
    } }
}

/** For a doctor at any other hospital: the patient's code opens their record, and the patient sees who looked. */
@Composable
fun OpenRecord(first: String = "", by: String = "", back: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var code by typing(first); var who by typing(by); var got by remember { mutableStateOf<Row?>(null) }
    fun open() = d.run("life.open", obj("code" to code, "by" to who)) { got = it.row() }
    LaunchedEffect(Unit) { if (first.isNotBlank() && by.isNotBlank()) open() }
    Page("Patient record", { if (got != null) { got = null; code = "" } else back() }, true, kick = "Access & security", sub = "Open a shared record with the 10-letter code from the patient. No sign-in needed.", deep = true) {
        val x = got
        if (x != null) { val p = x.row("patient")!!; val ill = p.texts("allergies")
            Card { Across { Face(p.s("name"), 58.dp); Grow { T(p.s("name"), size = S.lead, w = 6); Small(join(p["sex"], age(p["dob"])?.let { "$it years" }, p["blood"]?.let { "blood group $it" })) } }; if (ill.isNotEmpty()) Notice("Allergic to ${ill.joinToString(", ")}"); Small("Shared by the patient through ${x["hospital"]}. ${app.t("canSee", "x" to dayTime(x.n("until")))}") }
            Card { Timeline(x.rows("items")) }; Btn("Close this record", Look.Plain) { got = null; code = "" }
        } else Card { Across(top = true) { Tile("lock"); T("The patient makes a code in their app and gives it to you. They choose how long it works, and they can see that you opened it.", Modifier.weight(1f)) }
            Field("Code from the patient", code, { code = it }, keys = Keys.Capitals, max = 13); Field("Your name and hospital", who, { who = it }, "The patient will see this", max = 80)
            Send(d, "Open the record", code.isNotBlank() && who.isNotBlank()) { open() } }
    }
}
