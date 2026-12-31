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

val BLOOD_GROUPS: List<Option> = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-").map { it to it }
fun words(x: String) = x.split(",").map { it.trim() }.filter { it.isNotEmpty() }

@Composable
fun Readings(visitId: String, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val boxes = remember { listOf("sys" to "BP, upper", "dia" to "BP, lower", "pulse" to "Pulse per minute", "spo2" to "Oxygen %", "temp" to "Temperature °C", "pain" to "Pain, 0 to 10") }; val typed = remember { mutableStateMapOf<String, String>() }
    Tiles(boxes, 140.dp) { (k, label) -> Field(label, typed[k] ?: "", { typed[k] = it }, keys = Keys.Decimal, max = 6) }
    Send(d, "Save readings") { d.run("vitals.add", some("visitId" to visitId, *boxes.map { it.first to typed[it.first]?.toBigDecimalOrNull() }.toTypedArray())) { val r = it.row(); app.say(if (r?.yes("queued") == true) "Saved on this phone. The doctor is not alerted yet, so call them if something is wrong" else if (r?.get("alarm") != null && r["alarm"] != "false") "Saved. The doctor has been alerted" else "Readings saved"); done() } }
}
@Composable
fun NoteForm(visitId: String, done: () -> Unit) {
    val d = doer(); var text by typing(); var shared by remember { mutableStateOf(false) }
    Field("Note", text, { text = it }, many = true, max = 2000); Toggle("Show to the family", shared, "Write it in plain words. They will see it on their home screen") { shared = it }
    Send(d, if (shared) "Save and share" else "Save for staff", text.isNotBlank()) { d.run("note.add", obj("visitId" to visitId, "text" to text, "shared" to shared), "Note saved") { done() } }
}
private val PREP = mapOf("fasting" to "Nothing to eat for 8 to 12 hours before", "full_bladder" to "A full bladder is needed", "no_metal" to "Jewellery and metal come off before")
/** Finds a medicine or a test, then asks only for what that kind needs. An allergy stops the order until the doctor decides. */
@Composable
fun OrderForm(visitId: String, medicine: Boolean, done: () -> Unit) {
    val app = LocalApp.current; val got = load("catalog"); val d = doer(); var q by typing(); var item by remember { mutableStateOf<Row?>(null) }; var at by remember { mutableStateOf(listOf("08:00", "20:00")) }; var days by typing("5"); var dose by typing("1"); var food by typing("after"); var allergy by remember { mutableStateOf<List<String>?>(null) }; var reason by typing(); var urgent by remember { mutableStateOf(false) }; var why by typing()
    ShowList(got) { all -> val i = item; Stack {
        if (i == null) { Search(q, { q = it }); val list = all.filter { (if (medicine) it["category"] == "medicine" else it["category"] in listOf("lab", "scan")) && matches(q, it["label"]) }; if (list.isEmpty()) Muted("Nothing matches"); Rows(list) { x -> Item({ item = x }) { T(x.s("label"), Modifier.weight(1f), w = 5); if (medicine && app.has("pharmacy")) { val n = x.n("stock"); Small(if (n > 0) "$n in stock" else "Out of stock", color = if (n > 0) C.ink2 else C.bad) } } } }
        else {
            Across { T(i.s("label"), Modifier.weight(1f), S.lead, 6); Btn("Change", Look.Quiet) { item = null; allergy = null } }
            if (medicine) { Checks("When", listOf("08:00" to "Morning", "14:00" to "Afternoon", "20:00" to "Night", "22:00" to "Bedtime"), at) { at = it }; Across(top = true) { Field("Units each time", dose, { dose = it }, keys = Keys.Decimal, max = 5, modifier = Modifier.weight(1f)); Field("Days", days, { days = it }, keys = Keys.Number, max = 3, modifier = Modifier.weight(1f)) }; Pick("Food", listOf("before" to "Before", "after" to "After", "any" to "Any time"), food) { food = it } }
            if (!medicine) { PREP[i["prep"]]?.let { Notice("$it. The patient sees this on the phone", Tone.Plain, "clock") }; Field("What are you looking for? (optional)", why, { why = it }, "The lab and the radiologist read this", max = 200); Toggle("Urgent", urgent, "Goes to the top of their list") { urgent = it } }
            allergy?.let { Notice("This patient is allergic to ${it.joinToString(", ")}. Choose another medicine, or write why it is still needed"); Field("Reason to go ahead", reason, { reason = it }) }
            Send(d, if (allergy != null) "Order despite allergy" else "Place order", (!medicine || at.isNotEmpty()) && (allergy == null || reason.trim().length > 2), if (allergy != null) Look.Danger else Look.Main) {
                val more: Array<Pair<String, Any?>> = if (medicine) arrayOf("times" to at.sorted(), "days" to (days.toIntOrNull() ?: 0), "dose" to dose, "food" to food) else arrayOf("urgent" to urgent, "reason" to why.trim().ifEmpty { null })
                d.run("order.add", some("visitId" to visitId, "code" to i.id, *more, "allergyReason" to reason.takeIf { allergy != null })) { val a = it.row()?.texts("allergy") ?: emptyList(); if (a.isNotEmpty()) allergy = a else done() }
            }
        }
    } }
}
@Composable
fun FitToGo(visitId: String, done: () -> Unit) {
    val d = doer(); var found by typing(); var home by typing(); var advice by typing(); var next by typing()
    Muted("This starts the way home: the nurse and the pharmacy begin together, then billing, then the insurer. Tests that have not started are cancelled.")
    Field("What was found (optional)", found, { found = it }, many = true); Field("Medicines at home (optional)", home, { home = it }, "One on each line, with how often and for how long", many = true); Field("Advice for the family", advice, { advice = it }, "In plain words: care at home, food, and when to come back", many = true); DateField("Next visit (optional)", next, { next = it }, min = today()); Small("This becomes the discharge summary the family can print.")
    Send(d, "Start discharge", advice.isNotBlank()) { d.run("visit.fit", obj("visitId" to visitId, "advice" to advice, "diagnosis" to found, "home" to home, "followUp" to next.ifEmpty { null }), "Discharge started") { done() } }
}
@Composable
fun FinishVisit(visitId: String, done: () -> Unit) {
    val d = doer(); var found by typing(); var advice by typing(); var next by typing()
    Muted("All of this is optional. It is printed on the prescription, and the patient sees the advice on their phone."); Field("What was found", found, { found = it }); Field("Advice", advice, { advice = it }, "In plain words", many = true); DateField("Next visit", next, { next = it }, min = today())
    Send(d, "Finish") { d.run("opd.finish", obj("visitId" to visitId, "advice" to advice, "diagnosis" to found, "followUp" to next.ifEmpty { null }), "Visit finished") { done() } }
}
/** Corrects what the whole hospital relies on, so it says out loud what a change will switch off. */
@Composable
fun Correct(visitId: String, allergies: List<String>, blood: String?, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val doc = app.role == "doctor"; var text by typing(allergies.joinToString(", ")); var group by remember { mutableStateOf(blood) }; val list = words(text); val gone = allergies.filter { a -> list.none { it.equals(a, true) } }
    Field("Allergies", text, { text = it }, "Separate with commas. Use the medicine’s own name, for example penicillin"); if (gone.isNotEmpty()) Notice("This removes ${gone.joinToString(", ")}. Doctors will no longer be warned about it", Tone.Warn)
    if (doc) { Pick("Blood group", BLOOD_GROUPS, group) { group = it }; if (blood != null && group != blood) Notice("Change the blood group only after a second test agrees", Tone.Warn) }
    fun rest() = d.run("allergies.set", obj("visitId" to visitId, "allergies" to list), "Saved. Every doctor and nurse sees this") { done() }
    Send(d, "Save") { if (doc && group != null && group != blood) d.run("blood.correct", obj("visitId" to visitId, "group" to group)) { rest() } else rest() }
}
@Composable
fun Leave(visitId: String, done: () -> Unit) {
    val d = doer(); var gate by typing()
    Muted("Ask the family for the 4-digit code on their phone. It appears only when every step is finished."); Field("Gate code", gate, { gate = it }, keys = Keys.Number, max = 4)
    Send(d, "Confirm", gate.length == 4) { d.run("visit.leave", obj("visitId" to visitId, "gate" to gate), "Bed sent for cleaning") { done() } }
}
