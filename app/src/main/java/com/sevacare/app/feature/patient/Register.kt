package com.sevacare.app.feature.patient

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

val SEXES = listOf("female" to "Female", "male" to "Male", "other" to "Other")

/** For a phone number the hospital has not seen before. */
@Composable
fun Register() {
    val app = LocalApp.current; val d = doer(); var name by typing(); var dob by typing(); var sex by remember { mutableStateOf<String?>(null) }
    Page("Tell us who you are", narrow = true, sub = app.info?.s("hospital")) {
        Muted("This creates your patient record, so you can book a doctor. If a family member is the patient, ask them to add your number instead.")
        Btn(app.t("sos"), Look.Danger, "ambulance") { app.go("emergency") }
        Card { Field("Full name", name, { name = it }); DateField("Date of birth", dob, { dob = it }, max = today(), typed = true); Pick("Sex", SEXES, sex) { sex = it }
        Problem(d); Btn("Create my record", on = name.isNotBlank() && dob.isNotEmpty() && sex != null, busy = d.busy != null, full = true) { d.run("patient.registerSelf", obj("name" to name, "dob" to dob, "sex" to sex), "Record created") { app.launch { app.loadMe(); app.goFirst() } } } }
    }
}
