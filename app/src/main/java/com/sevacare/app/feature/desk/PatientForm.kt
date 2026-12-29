package com.sevacare.app.feature.desk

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
import com.sevacare.app.feature.clinical.words
import com.sevacare.app.feature.patient.SEXES

/** One form for a new patient and for correcting an old one. */
@Composable
fun PatientForm(d: Doer, label: String, first: Row? = null, save: (Array<Pair<String, Any?>>) -> Unit) {
    val known = first?.takeIf { !it.yes("unknown") }; var name by typing(known?.s("name") ?: ""); var phone by typing(first?.s("phone") ?: ""); var dob by typing(known?.s("dob") ?: ""); var sex by remember { mutableStateOf(first?.get("sex")) }; var allergies by typing(first?.texts("allergies")?.joinToString(", ") ?: ""); var blood by typing(first?.s("blood") ?: ""); var abha by typing(first?.s("abha") ?: "")
    Field("Full name", name, { name = it }); Field("Mobile number", phone, { phone = it }, if (first?.get("phone") != null) "Whoever has this number can open the patient’s records. Check it twice" else "The patient signs in to the app with this number", Keys.Phone, prefix = "+91"); DateField("Date of birth", dob, { dob = it }, max = today(), typed = true); Pick("Sex", SEXES, sex) { sex = it }
    Field("Allergies", allergies, { allergies = it }, if (first != null) "Add new ones here. Only a doctor or nurse can remove one" else "Separate with commas, for example penicillin, ibuprofen"); Pick("Blood group", listOf("" to "Not known") + BLOOD_GROUPS, blood) { blood = it }; Field("ABHA number (optional)", abha, { abha = it }, "The 14-digit health ID, if they have one", Keys.Number, max = 17)
    Send(d, label, name.isNotBlank() && phone.isNotEmpty() && dob.isNotEmpty() && sex != null) { save(arrayOf("name" to name, "phone" to phone, "dob" to dob, "sex" to sex, "blood" to blood, "abha" to abha, "allergies" to words(allergies))) }
}
@Composable
fun EditPatient(id: String, done: () -> Unit) {
    val d = doer(); val got = load("patient.get", obj("id" to id)); var q by typing(); val unknown = got.row?.yes("unknown") == true
    val found = load("patients.search", if (unknown && q.trim().length > 2) obj("q" to q) else null); val same = found.rows.filter { it.id != id && !it.yes("unknown") }
    if (unknown) {
        Notice("This person was admitted without a name. If they have been here before, find them first, so there is only one file", Tone.Warn); Field("Have they been here before?", q, { q = it }, "Search by name, phone or hospital number")
        same.forEach { x -> Across { Grow { T(x.s("name"), w = 6); Small(join(x["uhid"], x["phone"])) }; Sure("Same person", "Yes, join the files", Look.Plain, busy = d.busy == x.id, a11y = "${x["name"]} is the same person") { d.run("patient.merge", obj("fromId" to id, "toId" to x.id), "Files joined", x.id) { done() } } } }
        if (found.data != null && same.isEmpty()) Muted("No match. Fill in their details below")
    }
    val p = got.row ?: return Loading(got.error); PatientForm(d, "Save details", p) { d.run("patient.update", obj("id" to id, *it), "Details saved") { done() } }
}
