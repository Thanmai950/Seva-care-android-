package com.sevacare.app.feature.insurance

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

/** The patient's policies and papers, kept once and ready before the next visit. */
@Composable
fun MyInsurance(patientId: String) {
    val app = LocalApp.current; val got = load("policy.list", obj("patientId" to patientId)); val d = doer(); var edit by remember { mutableStateOf<Row?>(null) }
    fun start(p: Row) { d.error = null; edit = p }
    Section(app.t("myInsurance"), { Btn(app.t("addPolicy"), Look.Quiet, "plus") { start(Row(NOTHING)) } }) { ShowList(got) { list -> Stack {
        if (list.isEmpty()) Muted(app.t("policyWhy"))
        list.forEach { p -> Card { Across(top = true) { Grow(4) { T(p.s("insurer"), w = 6); Small(p.s("policy_no") + (p["tpa"]?.let { ", through $it" } ?: "")); Small(policyLine(p), color = C.ink); if (p["valid_to"]?.let { it < today() } == true) Tag("Expired", Tone.Bad, "alert") }; Btn("Change", Look.Quiet, a11y = "Change ${p["insurer"]} policy") { start(p) } } } }
        Papers(patientId)
    } } }
    edit?.let { p -> val old = p["id"]; Sheet(if (old != null) "Change policy" else app.t("addPolicy"), { edit = null }) {
        PolicyForm(d, "Save policy", p.takeIf { old != null }) { d.run("policy.save", obj("patientId" to patientId, *it.toList().toTypedArray()), "Policy saved") { edit = null } }
        if (old != null) Sure("Remove", "Yes, remove this policy", Look.Danger, full = true, busy = d.busy == "policy.remove") { d.run("policy.remove", obj("patientId" to patientId, "id" to old), "Policy removed") { edit = null } }
    } }
}
