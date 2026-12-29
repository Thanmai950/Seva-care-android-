package com.sevacare.app.feature.welcome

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
import androidx.compose.ui.autofill.ContentType
import com.sevacare.app.shared.ROLE_NAME

/** Everyone signs in the same way, with a code sent to their phone. */
@Composable
fun SignIn() {
    val app = LocalApp.current; val d = doer(); var phone by typing(); var code by typing(); var sent by remember { mutableStateOf(false) }; var sample by remember { mutableStateOf<String?>(null) }
    if (!sent) {
        Field("Mobile number", phone, { phone = it }, "We will send a 6-digit code. Patients, attenders and staff all sign in here", Keys.Phone, max = 14, prefix = "+91", fill = ContentType.PhoneNumberNational)
        Send(d, "Send code") { d.run("auth.request", obj("phone" to phone)) { sample = it.row()?.get("demoCode"); sent = true } }
    } else {
        Field("Code sent to $phone", code, { code = it }, sample?.let { "Sample hospital: use $it" } ?: "It can take a minute to arrive", Keys.Number, max = 6, fill = ContentType.SmsOtpCode)
        Send(d, "Sign in") { d.run("auth.verify", obj("phone" to phone, "code" to code)) { val r = it.row(); val wrong = r?.get("error"); if (wrong != null) d.error = wrong else r?.get("token")?.let { t -> app.launch { app.enter(t) } } } }
        Btn("Use another number", Look.Quiet) { sent = false; code = ""; d.error = null }
    }
    if (app.info?.yes("demo") == true) SamplePeople()
}
/** Only at the sample hospital: a way in as each kind of person. */
@Composable
private fun SamplePeople() {
    val app = LocalApp.current; val got = load("demo.people"); val d = doer()
    fun hat(p: Row) = p.rows("hats").first()
    ShowList(got) { all ->
        fun first(r: String, n: Int = 1) = all.filter { hat(it)["role"] == r }.take(n)
        val divya = all.filter { it["name"] == "Divya Suresh" }; val top = listOf("doctor", "chairman", "board")
        val list = divya + all.filter { hat(it)["role"] == null && it !in divya } + first("chairman") + first("board") + first("doctor", 2) + all.filter { hat(it)["role"].let { r -> r != null && r !in top } }
        Stack(8) {
            Hair()
            if (app.canStartEmpty) Panel { T("Setting up your own hospital?", w = 6); Muted("Start with an empty one and follow the setup, as an administrator would."); Btn("Set up a new hospital", Look.Line) { app.launch { app.startEmpty() } } }
            T("Or look around as someone at the sample hospital", w = 6); Problem(d)
            Rows(list) { p -> val h = hat(p); Go(p.s("name"), when (h["type"]) { "staff" -> ROLE_NAME[h["role"]]; "patient" -> "Patient"; else -> "${h["relation"]} of ${h["name"]}" }, d.busy == null, { Dot(h["role"] ?: "family") }) { d.run("demo.enter", obj("userId" to p.id), tag = p.id) { it.row()?.get("token")?.let { t -> app.launch { app.enter(t) } } } } }
        }
    }
}
