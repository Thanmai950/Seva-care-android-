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

private class Part(val key: String, val name: String, val note: String)
private val PARTS = listOf(Part("wards", "Wards and beds", "Admit patients, move beds and plan the way home"), Part("insurance", "Cashless insurance", "Policies, claims and insurer clocks"), Part("pharmacy", "Pharmacy", "Give out medicines and keep stock. When off, doctors still prescribe"), Part("lab", "Lab and scans", "Do tests here. When off, doctors still advise tests"), Part("theatre", "Operation theatre", "Book operations and run the safety checks"), Part("blood", "Blood bank", "Keep blood bags, check that they suit the patient and give them out"), Part("ambulance", "Ambulances", "Answer emergencies, send your own ambulances and take bookings"))
private val PRESET = mapOf("clinic" to listOf("pharmacy", "lab"), "hospital" to listOf("wards", "insurance", "pharmacy", "lab"), "large" to PARTS.map { it.key })
private fun lines(x: String) = x.split('\n', ',').map { it.trim() }.filter { it.isNotEmpty() }

/** Name, size and what the hospital offers. The menus follow from this. */
@Composable
fun Details(x: Row, back: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val saved = x.yes("saved"); val chair = "chairman" in x.texts("jobs")
    var name by typing(if (saved) x.s("name") else ""); var phone by typing(x.s("phone")); var address by typing(x.s("address")); var depts by typing(x.texts("departments").joinToString("\n")); var theatres by typing(x.texts("theatres").ifEmpty { listOf("Theatre 1") }.joinToString("\n")); var fee by typing(typed(x.num("consultFee"))); var limit by typing(typed(x.num("approveAbove"))); var kind by typing(x["kind"] ?: "hospital"); var parts by remember { mutableStateOf(if (saved) x.texts("parts") else PRESET.getValue("hospital")) }
    Page("Hospital details", back, true, kick = "Setup") {
        Field("Hospital name", name, { name = it }); Field("Phone for patients (optional)", phone, { phone = it }, keys = Keys.Phone); Field("Address (optional)", address, { address = it }); Pick("What are you setting up?", listOf("clinic" to "Clinic, no beds", "hospital" to "Hospital", "large" to "Hospital with theatres"), kind) { kind = it; parts = PRESET.getValue(it) }
        Section("What you offer") { PARTS.filter { "wards" in parts || it.key !in listOf("theatre", "blood") }.forEach { p -> Toggle(p.name, p.key in parts, p.note) { on -> parts = if (on) parts + p.key else parts - p.key } } }
        Field("Departments", depts, { depts = it }, "One on each line, for example General medicine", many = true); if ("theatre" in parts && "wards" in parts) Field("Operation theatres", theatres, { theatres = it }, "One on each line", many = true)
        Field("Usual consultation fee", fee, { fee = it }, "Enter 0 if consultations are free. Each doctor can have their own fee", Keys.Decimal, prefix = "₹"); if (!chair) Field("Ask the chairman above (optional)", limit, { limit = it }, "Spending and discounts above this amount need the chairman. Leave empty for no limit", Keys.Number, prefix = "₹")
        Problem(d); Btn("Save", on = name.isNotBlank() && toPaise(fee) != null, busy = d.busy != null) { d.run("setup.save", obj("name" to name, "kind" to kind, "phone" to phone, "address" to address, "parts" to parts, "departments" to lines(depts), "theatres" to if ("theatre" in parts) lines(theatres) else emptyList(), "consultFee" to toPaise(fee), "approveAbove" to if (chair) x.num("approveAbove") else toPaise(limit)), "Saved") { app.launch { app.reloadInfo() }; back() } }
    }
}
