package com.sevacare.app.feature.welcome

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.style.TextAlign
import com.sevacare.app.shared.ROLE_NAME

private const val CODE = "123456"
private const val PASSWORD = "Seva@123"
/** The three doors on the first screen, and who uses each one. */
private val GROUPS = listOf(Triple("patient", "Patients and family", listOf("patient", "attender")), Triple("care", "Doctors, nurses and ward", listOf("doctor", "nurse", "support", "driver")), Triple("desk", "Desks", listOf("reception", "billing", "insurance", "pharmacy", "lab", "imaging")), Triple("desk", "Leading the hospital", listOf("chairman", "board", "admin")), Triple("desk", "Insurance companies, sample only", listOf("insurer")))
/** A number the way people write it: 90000 00013. */
private fun tidy(phone: String) = phone.replace(Regex("^\\+?91(?=\\d{10}$)"), "").replace(Regex("^(\\d{5})(\\d{5})$"), "$1 $2")

/** The ten digits of an Indian mobile number, once they are all there. */
private fun mobile(phone: String) = phone.filter(Char::isDigit).let { if (it.length > 10) it.replace(Regex("^(91|0)(?=\\d{10}$)"), "") else it }.takeIf { Regex("[6-9]\\d{9}").matches(it) }

/** Everyone signs in here with their mobile number: with a code sent to the phone, or with a password they have set. */
@Composable
fun SignIn(way: String, change: (String) -> Unit, door: String, scroll: ScrollState, record: (String, String) -> Unit) {
    val app = LocalApp.current; val d = doer(); val scope = rememberCoroutineScope(); val demo = app.info?.yes("demo") == true
    var phone by typing(); var code by typing(); var password by typing(); var sent by remember { mutableStateOf(false) }; var key by typing(); var who by typing(); var picking by remember { mutableStateOf(false) }
    fun ask(then: () -> Unit = {}) { val to = phone; d.run("auth.request", obj("phone" to to)) { if (phone == to) { sent = true; then() } } }
    fun enter() {
        if (way == "record") return record(key, who)
        if (way == "code" && !sent) return ask()
        val ok: (kotlinx.serialization.json.JsonElement) -> Unit = { val r = it.row(); val wrong = r?.get("error"); if (wrong != null) d.error = wrong else r?.get("token")?.let { t -> app.launch { app.enter(t) } } }
        if (way == "code") d.run("auth.verify", obj("phone" to phone, "code" to code), then = ok) else d.run("auth.password", obj("phone" to phone, "password" to password), then = ok)
    }
    /** The last digit of a mobile number sends the OTP, so nobody has to look for the button. */
    fun typed(x: String) { val before = mobile(phone); phone = x; if (sent && mobile(x) != before) { sent = false; code = "" }; if (way == "code" && !sent && mobile(x) != null && mobile(x) != before) ask() }
    /** The last digit of the OTP signs the person in. */
    fun coded(x: String) { val before = code; code = x; if (x.length == 6 && x != before) enter() }
    /** Fills in a sample person's number with the sample code or password. */
    fun use(p: Row) { picking = false; phone = tidy(p.s("phone")); d.error = null; if (way == "password") password = PASSWORD else { sent = false; ask { code = CODE } }; scope.launch { scroll.animateScrollTo(0) } }
    @Composable fun form() {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { T("Sign in to SevaCare", size = 21.sp, heading = true); Muted("Appointments, reports, bills and the work of the day") }
        Segments("How to sign in", listOf("code" to "Mobile OTP", "password" to "Password", "record" to "Record code"), way, pale = true) { change(it); d.error = null }
        if (way == "record") { Muted("For a doctor at any hospital. The patient makes a code in their app, chooses how long it works and sees that you opened it."); Field("Code from the patient", key, { key = it }, keys = Keys.Capitals, max = 13); Field("Your name and hospital", who, { who = it }, "The patient will see this", max = 80) }
        else {
            Box { Field("Mobile number", phone, { typed(it) }, keys = Keys.Phone, max = 14, prefix = "+91", fill = ContentType.PhoneNumberNational); if (way == "code" && sent) Box(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 12.dp)) { Tag("OTP sent", Tone.Good) } }
            if (way == "password") Field("Password", password, { password = it }, if (demo) "Sample hospital: $PASSWORD" else "No password yet? Sign in with an OTP, then set one in your account", max = 100, fill = ContentType.Password, secret = true)
            else if (sent) CodeField("6-digit OTP sent to $phone", code, if (demo) "Sample hospital: the OTP is always $CODE" else "It can take a minute to arrive") { coded(it) }
            else Small(if (demo) "New here? Type your own number to join as a patient. The OTP is always $CODE" else "We will send a 6-digit OTP. A new number becomes a new patient.")
        }
        Problem(d); Btn(if (way == "record") "Open the record" else if (way == "code" && !sent) "Send OTP" else "Verify & Enter", icon = if (way == "record") "lock" else null, busy = d.busy != null, on = if (way == "record") key.isNotBlank() && who.isNotBlank() else phone.isNotBlank(), full = true) { enter() }
        if (way == "code" && sent) Box(Modifier.fillMaxWidth(), Alignment.Center) { Btn("Use another number", Look.Quiet) { sent = false; code = ""; d.error = null } }
    }
    if (wideScreen) Card { form() } else Stack { form() }
    if (demo && way != "record") { Btn("Choose a sample login", Look.Line, "family", full = true) { picking = true }; if (picking) Sheet("Sample logins", { picking = false }) { SamplePeople(d.busy == null, door, phone, use = ::use) } }
}
/** Changing to another sample person from inside, to show one story through many people. */
@Composable
fun SwitchPerson(close: () -> Unit) {
    val app = LocalApp.current; var busy by remember { mutableStateOf(false) }
    Sheet("Switch person", close) { SamplePeople(!busy, inside = true) { p -> if (p.id == app.me?.id) close() else { busy = true; app.launch { runCatching { app.swap(p.id, p.s("name")) }.onFailure { app.say(it.message ?: "Something went wrong. Try again") }; busy = false } } } }
}
/** Only at the sample hospital: everyone who can sign in, with their numbers. */
@Composable
private fun SamplePeople(on: Boolean, door: String = "", phone: String = "", inside: Boolean = false, use: (Row) -> Unit) {
    val app = LocalApp.current; val got = load("demo.people")
    fun hat(p: Row) = p.rows("hats").first()
    fun kind(p: Row) = hat(p).let { if (it["type"] == "staff") it.s("role") else it.s("type") }
    Stack {
        if (inside) Small("Everything done so far stays, so you can follow one patient from desk to desk. All of them are invented.")
        else Wrap { Tag("OTP $CODE", Tone.Good); Tag("Password $PASSWORD", Tone.Good) }
        if (!inside) Small("Press a person to fill in their number, then press Verify & Enter. All of them are invented.")
        ShowList(got) { all -> Stack(16) { GROUPS.sortedBy { it.first != door }.forEach { (_, name, kinds) -> Stack(8) { Small(name, Modifier.semantics { heading() })
            Rows(all.filter { kind(it) in kinds }.sortedWith(compareBy({ kinds.indexOf(kind(it)) }, { it.s("phone") }))) { p -> val h = hat(p); val number = tidy(p.s("phone")); val chosen = if (inside) p.id == app.me?.id else number == phone
                CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides if (chosen) Color.White else C.ink, LocalWall provides chosen, LocalFirst provides chosen) { Box(Modifier.background(if (chosen) C.brand else Color.Transparent).semantics { selected = chosen }) { Item({ use(p) }, on = on) { Face(p.s("name")); Grow { T(p.s("name"), w = 6); Small(when (h["type"]) { "staff" -> h["company"] ?: ROLE_NAME[h["role"]] ?: ""; "patient" -> "Patient"; else -> "${h["relation"]} of ${h["name"]}" }) }; T(number, size = S.small, w = 5) } } }
            } } } } }
        if (inside && app.canStartEmpty) Panel { Across(top = true) { Tile("clock"); Grow(4) { T("Showing it to someone new?", w = 6); Small("Everything done here is forgotten, and the sample hospital is as it was at first.") } }; Btn("Start the sample again", Look.Line) { app.launch { app.startAgain() } } }
        if (!inside && app.canStartEmpty) Panel { Across(top = true) { Tile("setup"); Grow(4) { T("Setting up your own hospital?", w = 6); Small("Start with an empty one and follow the setup, as an administrator would.") } }; Btn("Set up a new hospital", Look.Line) { app.launch { app.startEmpty() } } }
    }
}

/** A password is optional. The code sent to the phone always works too. */
@Composable
fun Password(done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var old by typing(); var next by typing()
    Muted("With a password you can sign in without waiting for an OTP. The OTP keeps working too.")
    if (app.me?.yes("password") == true) Field("Old password", old, { old = it }, max = 100, fill = ContentType.Password, secret = true)
    Field("New password", next, { next = it }, "At least 8 characters. Not your name, phone number or 12345678", max = 100, fill = ContentType.NewPassword, secret = true)
    Send(d, "Save password", next.length >= 8) { d.run("me.password", some("password" to next, "old" to old.ifEmpty { null }), "Password saved") { done() } }
}
