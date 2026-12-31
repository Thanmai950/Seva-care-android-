package com.sevacare.app.feature.setup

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

private val KINDS = listOf("doctor" to "Doctor visits", "nursing" to "Nursing", "procedure" to "Operations and procedures", "lab" to "Lab tests", "scan" to "Scans", "supplies" to "Supplies", "blood" to "Blood", "ambulance" to "Ambulance")
/** Common names only. Every price is the hospital's own. */
private val COMMON = mapOf(
    "doctor" to "Doctor ward visit|Specialist ward visit|Emergency doctor visit", "nursing" to "Nursing care, one day|Intensive care nursing, one day", "procedure" to "Wound dressing|Stitches|Plaster|Injection|IV drip|Normal delivery|Caesarean delivery|Appendix surgery|Hernia surgery|Cataract surgery|Operation theatre, one hour",
    "lab" to "Complete blood count|Blood sugar, fasting|Blood sugar, after food|HbA1c|Lipid profile|Kidney function test|Liver function test|Thyroid profile|Urine routine|Dengue test|Malaria test|Blood group", "scan" to "Chest X-ray|Ultrasound, abdomen|Pregnancy scan|ECG|Echo|CT scan, head|MRI, spine", "blood" to "Cryoprecipitate, one bag|Grouping and crossmatch", "ambulance" to "Oxygen on the way|Waiting, one hour|Attendant nurse, one trip", "supplies" to "Gloves, masks and gowns|Toiletry kit|Attender meal",
    "medicine" to "Paracetamol 650 mg|Amoxicillin 500 mg|Azithromycin 500 mg|Cetirizine 10 mg|Pantoprazole 40 mg|Ondansetron 4 mg|Ibuprofen 400 mg|Metformin 500 mg|Amlodipine 5 mg|Telmisartan 40 mg|Atorvastatin 10 mg|ORS sachet",
)
private val PRICE = Regex("""^(.*?)\s*[\t,;]\s*₹?\s*(\d[\d,]*(?:\.\d{1,2})?)\s*$""")
private fun rowsOf(x: String) = x.lines().map { it.trim() }.filter { it.isNotEmpty() }
/** A name and a price on each line. Lines without a price are left out. */
fun prices(text: String): List<Pair<String, Long>> = rowsOf(text).mapNotNull { r -> PRICE.find(r)?.let { m -> val name = m.groupValues[1].trim(); val p = toPaise(m.groupValues[2]); if (name.isNotEmpty() && p != null) name to p else null } }

/** Two columns from a spreadsheet, checked line by line before anything is saved. */
@Composable
fun PasteList(medicines: Boolean, done: () -> Unit) {
    val d = doer(); var kind by typing(if (medicines) "medicine" else "lab"); var text by typing(); val good = prices(text); val bad = rowsOf(text).size - good.size
    Muted("Copy two columns from your spreadsheet, the name and the price, and paste them here. Or type one on each line, with a comma before the price."); if (!medicines) Pick("What are these?", KINDS, kind) { kind = it }
    Field("Names and prices", text, { text = it }, if (medicines) "For example: Paracetamol 650 mg, 3. The price is for one tablet or unit" else "For example: Complete blood count, 350", many = true, max = 200_000); if (text.isBlank()) Btn("Start from common names", Look.Plain) { text = COMMON.getValue(kind).split('|').joinToString("\n") { "$it, " } }
    if (text.isNotBlank()) T("${good.size} ready" + if (bad > 0) ", $bad still need a price and will be left out" else "", w = 5, color = if (bad > 0) C.warn else C.good)
    Send(d, if (good.isNotEmpty()) "Add ${good.size}" else "Add", good.isNotEmpty()) { d.run("tariff.add", obj("items" to good.map { mapOf("label" to it.first, "price" to it.second, "category" to kind) })) { done() } }
}
private val JOBS = listOf("ambulance|driver" to "driver", "doctor|surgeon|physician|consultant" to "doctor", "nurse|sister" to "nurse", "recep|front" to "reception", "bill|cash|account" to "billing", "insur|tpa|claim" to "insurance", "pharm" to "pharmacy", "x-?ray|radiograph|scan|imaging" to "imaging", "lab" to "lab", "admin|manager" to "admin", "support|ward boy|housekeep|clean|attendant|security" to "support").map { Regex(it.first, RegexOption.IGNORE_CASE) to it.second }
/** Name, number, job and department on each line. */
fun people(text: String): List<Map<String, String>> = rowsOf(text).mapNotNull { r -> val p = r.split('\t', ',', ';').map { it.trim() }; val phone = p.getOrElse(1) { "" }.filter(Char::isDigit); val role = JOBS.find { it.first.containsMatchIn(p.getOrElse(2) { "" }) }?.second; if (p[0].isNotEmpty() && phone.length >= 10 && role != null) mapOf("name" to p[0], "phone" to phone, "role" to role, "dept" to p.getOrElse(3) { "" }) else null }
@Composable
fun PasteStaff(done: () -> Unit) {
    val d = doer(); var text by typing(); var skipped by remember { mutableStateOf(emptyList<String>()) }; val good = people(text); val bad = rowsOf(text).size - good.size
    Muted("Paste four columns: name, mobile number, job and department. The department can be left out."); Field("Staff list", text, { text = it; skipped = emptyList() }, "For example: Dr Anil Rao, 9800000001, Doctor, Surgery", many = true, max = 200_000)
    if (text.isNotBlank()) T("${good.size} ready" + if (bad > 0) ", $bad need a number or a job we know" else "", w = 5, color = if (bad > 0) C.warn else C.good); if (skipped.isNotEmpty()) Notice("Already on the staff, so not changed: ${skipped.joinToString(", ")}", Tone.Warn)
    Send(d, if (good.isNotEmpty()) "Add ${good.size}" else "Add", good.isNotEmpty()) { d.run("staff.add", obj("people" to good), "Staff added") { skipped = it.row()?.texts("skipped") ?: emptyList(); if (skipped.isEmpty()) done() } }
}
