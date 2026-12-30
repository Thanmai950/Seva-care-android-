package com.sevacare.app.feature.blood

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
import com.sevacare.app.feature.clinical.BLOOD_GROUPS

val PART = linkedMapOf("red" to "Red cells", "whole" to "Whole blood", "plasma" to "Plasma", "platelets" to "Platelets")
private val PARTS: List<Option> = PART.toList()
fun bags(n: Number) = plural(n, "bag")
/** Which bags may be offered for a patient's tested group. The lab's own crossmatch still decides, and the server checks again. */
fun compatible(patient: String, bag: String, part: String): Boolean {
    fun abo(g: String) = g.dropLast(1).replace("O", "").toSet()
    if (part == "whole") return patient == bag
    // Plasma and platelets carry the giver's antibodies, so the rule for A and B runs the other way round.
    if (part != "red") return abo(bag).containsAll(abo(patient))
    return abo(patient).containsAll(abo(bag)) && (patient.endsWith("+") || bag.endsWith("-"))
}
/** A doctor asks for blood and sees at once whether anything in stock suits. */
@Composable
fun AskBlood(visitId: String, group: String?, done: () -> Unit) {
    val d = doer(); val got = load("blood.stock"); var part by typing("red"); var n by typing("1"); var why by typing(); var urgent by remember { mutableStateOf(false) }; val count = n.toIntOrNull() ?: 0
    Pick("Type", PARTS, part) { part = it }
    val have = if (group != null) got.row?.rows("bags")?.count { !it.yes("old") && it["part"] == part && compatible(group, it.s("grp"), part) } else null
    if (have != null) T(if (have > 0) "${bags(have)} in stock suit $group" else "Nothing in stock suits $group", w = if (have < count) 5 else 4, color = if (have < count) C.bad else C.ink2) else if (group == null) Muted("The blood group is not on file. The lab will test it")
    Field("How many bags", n, { n = it }, keys = Keys.Number, max = 2); Field("Why it is needed", why, { why = it }); Toggle("Urgent", urgent, "Alerts the blood bank right away") { urgent = it }
    Send(d, "Send to the blood bank", count > 0 && why.isNotBlank()) { d.run("blood.ask", obj("visitId" to visitId, "part" to part, "units" to count, "urgent" to urgent, "reason" to why), "Sent to the blood bank") { done() } }
}

/** Requests, the bags in stock by group, and what has expired. */
@Composable
fun BloodBank() {
    val got = load("blood.stock"); val d = doer(); var type by typing("red"); var add by remember { mutableStateOf(false) }; var open by remember { mutableStateOf<String?>(null) }; var give by remember { mutableStateOf<Row?>(null) }; var bad by remember { mutableStateOf<Row?>(null) }
    val all = got.row?.rows("bags") ?: emptyList(); val fresh = all.filter { !it.yes("old") }; fun of(g: String) = fresh.filter { it["part"] == type && it["grp"] == g }
    Page("Blood bank", big = got.row?.let { "${fresh.size}" }, sub = "bags in stock", alert = got.row?.rows("requests")?.size?.takeIf { it > 0 }?.let { "$it waiting for blood" }, aside = { Btn("Add a bag", Look.Plain, "plus") { add = true } }) { Show(got) { x ->
        val asked = x.rows("requests"); val old = all.filter { it.yes("old") }
        Section("Requests, ${asked.size}") { if (asked.isEmpty()) Muted("No one is waiting for blood"); asked.forEach { r -> val hot = r.yes("urgent"); val p = r.row("patient")!!; Card(if (hot) C.bad else C.hair, hot) {
            Wrap { if (hot) Tag("Urgent", Tone.Bad, "alert"); Wait(r.n("created_at"), if (hot) 15 else 120) }; Lead("${bags(r.n("units"))}, ${PART[r["part"]]?.lowercase()}"); T("${join(p["name"], r["bed"])}. ${p["blood"]?.let { "Group on file $it" } ?: "Group not known yet"}"); Small("${r["reason"]}. Asked by ${r["by"]}")
            Wrap { Btn("Give blood", a11y = "Give blood to ${p["name"]}") { give = r }; Sure("Cancel", "Yes, cancel it", Look.Quiet, busy = d.busy == r.id, a11y = "Cancel blood request for ${p["name"]}") { d.run("blood.cancel", obj("id" to r.id), "Request cancelled", r.id) } }
        } } }
        Problem(d)
        Section("In stock") { Pick("Type", PARTS, type) { type = it }; Tiles(BLOOD_GROUPS.map { it.first }, 78.dp) { g -> val n = of(g).size; Card(if (n < 2) C.bad else C.hair, press = { open = g }, modifier = Modifier.semantics(true) {}) { Column { Lead(g); T(if (n > 0) bags(n) else "None", w = if (n < 2) 5 else 4, color = if (n < 2) C.bad else C.ink2) } } } }
        if (old.isNotEmpty()) Section("Expired, throw away") { Rows(old) { b -> Item { Grow { T(b.s("bag_no"), w = 6); Small("${b["grp"]}, ${PART[b["part"]]?.lowercase()}. Expired ${dateLabel(b.s("expiry"))}", color = C.bad) }; Sure("Thrown away", "Yes, record it", Look.Plain, busy = d.busy == b.id, a11y = "Thrown away: ${b["bag_no"]}") { d.run("blood.discard", obj("id" to b.id, "reason" to "Expired"), "Recorded", b.id) } } } }
        x.rows("recent").takeIf { it.isNotEmpty() }?.let { Section("Finished") { Rows(it) { r -> Item { T("${r.row("patient")?.get("name")}, ${if (r["status"] == "issued") bags(r.num("issued") ?: r.n("units")) + " given" else "cancelled"}", Modifier.weight(1f)); Small(dayTime(r.n("done_at"))) } } } }
    } }
    if (add) Sheet("Add a bag", { add = false }) { AddBag(type) }
    open?.let { g -> Sheet("$g, ${PART[type]?.lowercase()}", { open = null }) { val list = of(g); if (list.isEmpty()) Empty("No bags of this group", "blood") else Rows(list) { b -> Item { Grow { T(b.s("bag_no"), w = 6); Small("Expires ${dateLabel(b.s("expiry"))}") }; Btn("Damaged", Look.Quiet, a11y = "${b["bag_no"]} is damaged") { open = null; d.error = null; bad = b } } } } }
    bad?.let { b -> Sheet("Remove ${b["bag_no"]}", { bad = null }) { var why by typing(); Field("What happened", why, { why = it }); Send(d, "Remove from stock", why.isNotBlank(), Look.Danger) { d.run("blood.discard", obj("id" to b.id, "reason" to why), "Removed") { bad = null } } } }
    give?.let { r -> Sheet("Blood for ${r.row("patient")?.get("name")}", { give = null }) { GiveBlood(r, fresh) { give = null } } }
}
@Composable
private fun AddBag(first: String) {
    val d = doer(); var type by typing(first); var group by remember { mutableStateOf<String?>(null) }; var bag by typing(); var expiry by typing()
    Pick("Group", BLOOD_GROUPS, group) { group = it }; Pick("Type", PARTS, type) { type = it }; Field("Bag number", bag, { bag = it }, "Printed under the barcode"); DateField("Expires on", expiry, { expiry = it }, min = today())
    Send(d, "Add to stock", group != null && bag.isNotBlank() && expiry.isNotEmpty()) { d.run("blood.add", obj("group" to group, "part" to type, "bag" to bag, "expiry" to expiry), "Bag added") { bag = "" } }
}
/** Gives blood only after the group tested now agrees with the file, the bag suits, and the crossmatch is done. */
@Composable
private fun GiveBlood(r: Row, stock: List<Row>, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var group by remember { mutableStateOf<String?>(null) }; var picked by remember { mutableStateOf(emptyList<String>()) }; var cross by remember { mutableStateOf(false) }; val units = r.n("units").toInt(); val file = r.row("patient")?.get("blood"); val g = group; val n = picked.size
    Muted("${bags(units)}, ${PART[r["part"]]?.lowercase()}. ${r["reason"]}"); Pick("Group in the sample you tested now", BLOOD_GROUPS, g) { group = it; picked = emptyList() }
    if (g != null && file != null && file != g) Notice("The file says $file. Stop and take a new sample. If the file is wrong, ask the doctor to correct it")
    else if (g != null) {
        // The same group first, then the bags that expire soonest.
        val fits = stock.filter { it["part"] == r["part"] && compatible(g, it.s("grp"), it.s("part")) }.sortedWith(compareByDescending<Row> { it["grp"] == g }.thenBy { it.s("expiry") }).take(9)
        if (fits.isEmpty()) Notice("No bag in stock suits this patient", Tone.Warn) else {
            Checks("Choose ${bags(units)}", fits.map { it.id to "${it["bag_no"]}, ${it["grp"]}, till ${dateLabel(it.s("expiry")).substringAfter(", ")}" }, picked) { picked = it }
            if (n > units) T("That is more than was asked for", w = 5, color = C.bad) else if (n in 1 until units) T("This closes the request with ${bags(n)}. The doctor can ask again for the rest", w = 5, color = C.warn)
            Toggle("Crossmatch done, and it is safe", cross, "With the patient’s own sample and these bags") { cross = it }
        }
    }
    Send(d, "Give these bags", n in 1..units && cross) { d.run("blood.issue", obj("id" to r.id, "group" to g, "bags" to picked, "crossmatch" to true)) { app.say(if (it.row()?.yes("billed") == true) "Given and added to the bill" else "Given. No price is set, so nothing was added to the bill"); done() } }
}
