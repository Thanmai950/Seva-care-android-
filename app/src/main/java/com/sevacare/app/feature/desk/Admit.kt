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
import com.sevacare.app.feature.insurance.PolicyForm
import com.sevacare.app.feature.insurance.policyLine

private fun doctors(app: Session): List<Option> = app.info?.rows("doctors")?.map { it.id to join(it["name"], it["dept"]) } ?: emptyList()

/** A bed, a doctor and a reason. With a policy, the cashless claim starts in the same step. */
@Composable
fun Admit(patientId: String, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val filed = load("policy.list", obj("patientId" to patientId)).rows; var bed by remember { mutableStateOf<String?>(null) }; var doctor by remember { mutableStateOf<String?>(null) }; var reason by typing(); var insured by remember { mutableStateOf(false) }; var policy by remember { mutableStateOf<String?>(null) }
    val chosen = policy ?: filed.firstOrNull()?.id ?: "new"; val ready = bed != null && doctor != null && reason.isNotBlank()
    fun admit(p: Map<String, Any?>?) = d.run("visit.admit", obj("patientId" to patientId, "bedId" to bed, "doctorId" to doctor, "reason" to reason, "policy" to p, *(if (p == null && insured) arrayOf("policyId" to chosen) else emptyArray())), "Admitted. Ward support will take the patient up") { done() }
    BedPick(bed) { bed = it }; Pick("Doctor in charge", doctors(app), doctor) { doctor = it }; Field("Reason for admission", reason, { reason = it })
    if (app.has("insurance")) Toggle("Has health insurance", insured, "Starts a cashless claim right away") { insured = it }
    if (insured && filed.isNotEmpty()) Pick("Policy", filed.map { it.id to "${it["insurer"]}, ${it["policy_no"]}" } + ("new" to "Another policy"), chosen) { policy = it }
    if (insured && chosen == "new") { if (ready) PolicyForm(d, "Admit") { admit(it) } else Muted("Choose the bed and the doctor and write the reason first. Then add the policy here.") }
    else { if (insured) filed.find { it.id == chosen }?.let { Muted(policyLine(it)) }; Send(d, "Admit", ready) { admit(null) } }
}
/** Everything a doctor needs to start, and nothing that can wait. */
@Composable
fun Emergency(done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var reason by typing(); var sex by remember { mutableStateOf<String?>(null) }; var years by typing(); var name by typing(); var bed by remember { mutableStateOf<String?>(null) }; var doctor by remember { mutableStateOf<String?>(null) }
    Muted("Give them a bed and a doctor now. Add the name and phone number when you know them."); Field("What happened", reason, { reason = it }, "For example: road accident, unconscious"); Pick("Sex", listOf("female" to "Female", "male" to "Male", "other" to "Not sure"), sex) { sex = it }; Field("Age, about", years, { years = it }, keys = Keys.Number, max = 3)
    BedPick(bed, listOf("emergency", "icu")) { bed = it }; Pick("Doctor", doctors(app), doctor) { doctor = it }; Field("Name, if known (optional)", name, { name = it })
    Send(d, "Admit now", sex != null && bed != null && doctor != null && reason.isNotBlank()) { d.run("patient.emergency", obj("sex" to sex, "age" to years.toIntOrNull(), "bedId" to bed, "doctorId" to doctor, "reason" to reason, "name" to name), "Admitted. The doctor has been alerted") { done() } }
}
