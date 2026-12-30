package com.sevacare.app.feature.clinical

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

/** Work list for anyone on their feet. Big targets, two presses from new to done. */
@Composable
fun Tasks() {
    val app = LocalApp.current; val got = load("tasks.list"); val d = doer(); var create by remember { mutableStateOf(false) }; val canAsk = app.role in listOf("nurse", "reception", "doctor")
    // Finished without internet, and still to be sent.
    val kept = app.waiting.filter { it.failed == null }.map { Row(it.input)["id"] }
    Page(app.t("openTasks"), big = got.row?.rows("tasks")?.size?.toString(), sub = app.t("doneToday", "x" to (got.row?.get("doneToday") ?: "0")), alert = got.row?.rows("tasks")?.count { it.yes("urgent") }?.takeIf { it > 0 }?.let { "$it ${app.t("urgent")}" }, aside = if (canAsk) ({ Btn("Ask ward support", icon = "plus") { create = true } }) else null) { Problem(d); Show(got) { x ->
        val list = x.rows("tasks").sortedWith(compareByDescending<Row> { it.yes("mine") }.thenByDescending { it.yes("urgent") }.thenBy { it.n("created_at") }); if (list.isEmpty()) Empty(app.t("noTasks"))
        list.forEach { t -> val hot = t.yes("urgent"); Card(if (hot) C.bad else C.hair, hot) {
            Ends { Wrap { if (hot) Tag(app.t("urgent"), Tone.Bad, "alert"); Wait(t.n("created_at"), t.num("limit_min")) }; t["patient"]?.let { Small(it) } }
            Column { Lead(app.t(t.s("kind"))); T(t.s("place"), size = S.title, w = 6); t["note"]?.let { Muted(if (t["kind"] == "nudge") app.t(stepWord(it)) else it) } }
            if (t["status"] == "open") Btn(app.t("take"), busy = d.busy == t.id, full = true) { d.run("task.take", obj("id" to t.id), tag = t.id) } else if (t.id in kept) Tag(app.t("doneLater"), Tone.Good, "check") else if (t.yes("mine")) Btn(app.t("done"), Look.Line, "check", d.busy == t.id, full = true) { d.run("task.done", obj("id" to t.id), tag = t.id) } else Muted("${t["takenBy"]} is on it")
        } }
    } }
    if (create) Sheet("Ask ward support", { create = false }) { NewTask { create = false } }
}
@Composable
private fun NewTask(done: () -> Unit) {
    val d = doer(); var kind by typing("wheelchair"); var place by typing(); var note by typing(); var urgent by remember { mutableStateOf(false) }
    Pick("What is needed", listOf("wheelchair" to "Wheelchair", "sample" to "Carry a sample", "cleaning" to "Cleaning", "linen" to "Bedsheet", "escort" to "Move a patient", "food" to "Food", "water" to "Water"), kind) { kind = it }; Field("Where", place, { place = it }, "Ward and bed"); Field("Note (optional)", note, { note = it }); Toggle("Urgent", urgent) { urgent = it }
    Send(d, "Send", place.isNotBlank()) { d.run("task.create", obj("kind" to kind, "place" to place, "note" to note, "urgent" to urgent), "Sent to ward support") { done() } }
}
