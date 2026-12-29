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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.launch
import androidx.compose.ui.autofill.ContentType
import com.sevacare.app.shared.ROLE_NAME

private const val CODE = "123456"
private const val PASSWORD = "Seva@123"
private val KINDS = listOf("Patients and family" to listOf("patient", "attender"), "Doctors and nurses" to listOf("doctor", "nurse"), "Desks and ward" to listOf("reception", "billing", "insurance", "pharmacy", "lab", "support"), "Leading the hospital" to listOf("chairman", "board", "admin"))
/** A number the way people write it: 90000 00013. */
private fun tidy(phone: String) = phone.replace(Regex("^\\+?91(?=\\d{10}$)"), "").replace(Regex("^(\\d{5})(\\d{5})$"), "$1 $2")

/** Everyone signs in here with their mobile number: with a code sent to the phone, or with a password they have set. */
@Composable
fun SignIn(back: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var way by typing("code"); var phone by typing(); var code by typing(); var password by typing(); var sent by remember { mutableStateOf(false) }; val demo = app.info?.yes("demo") == true
    val scroll = rememberScrollState(); val scope = rememberCoroutineScope(); val wide = roomy
    fun ask(then: () -> Unit = {}) = d.run("auth.request", obj("phone" to phone)) { sent = true; then() }
    fun enter() {
        if (way == "code" && !sent) return ask()
        val ok: (kotlinx.serialization.json.JsonElement) -> Unit = { val r = it.row(); val wrong = r?.get("error"); if (wrong != null) d.error = wrong else r?.get("token")?.let { t -> app.launch { app.enter(t) } } }
        if (way == "code") d.run("auth.verify", obj("phone" to phone, "code" to code), then = ok) else d.run("auth.password", obj("phone" to phone, "password" to password), then = ok)
    }
    /** Fills in a sample person's number with the sample code or password. */
    fun use(p: Row) { phone = tidy(p.s("phone")); d.error = null; if (way == "password") password = PASSWORD else { sent = false; ask { code = CODE } }; scope.launch { scroll.animateScrollTo(0) } }
    BackHandler { back() }
    Column(Modifier.fillMaxSize().background(C.floor).verticalScroll(scroll).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().drawBehind { bow(C.brand, size.height - 40.dp.toPx()) }.padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { IconBtn("back", "Back", Color.White, press = back); T(app.info?.s("hospital") ?: "SevaCare", Modifier.weight(1f), S.lead, 6, Color.White, lines = 1); Logo(40.dp) }
            T("Your hospital, your family and your health record in one place", Modifier.widthIn(max = 520.dp).fillMaxWidth(), S.title, 8, Color.White)
            Column(Modifier.padding(top = 4.dp).widthIn(max = 520.dp).fillMaxWidth().lift().padding(18.dp), Arrangement.spacedBy(14.dp)) { OnCard {
                T("Sign in", size = S.title, heading = true)
                Segments("How to sign in", listOf("code" to "OTP", "password" to "Password"), way) { way = it; d.error = null }
                if (way == "code" && sent) CodeField("OTP sent to $phone", code, if (demo) "Sample hospital: the OTP is always $CODE" else "It can take a minute to arrive") { code = it }
                else {
                    Field("Mobile number", phone, { phone = it }, if (way == "code") "We will send a 6-digit OTP. A new number becomes a new patient" else null, Keys.Phone, max = 14, prefix = "+91", fill = ContentType.PhoneNumberNational)
                    if (way == "password") Field("Password", password, { password = it }, if (demo) "Sample hospital: $PASSWORD" else "No password yet? Sign in with an OTP, then set one in your account", max = 100, fill = ContentType.Password, secret = true)
                }
                Problem(d); Btn(if (way == "code" && !sent) "Send OTP" else "Sign in", busy = d.busy != null, on = phone.isNotBlank(), full = true) { enter() }
                if (way == "code" && sent) Btn("Use another number", Look.Quiet) { sent = false; code = ""; d.error = null }
            } }
        }
        if (demo) CompositionLocalProvider(LocalRoom provides if (wide) 900.dp else 360.dp) { SamplePeople(phone, d.busy == null, ::use) }
        Spacer(Modifier.navigationBarsPadding())
    }
}
/** Only at the sample hospital: everyone who can sign in, with their numbers. */
@Composable
private fun SamplePeople(phone: String, on: Boolean, use: (Row) -> Unit) {
    val app = LocalApp.current; val got = load("demo.people")
    fun hat(p: Row) = p.rows("hats").first()
    fun kind(p: Row) = hat(p).let { if (it["type"] == "staff") it.s("role") else it.s("type") }
    Column(Modifier.widthIn(max = 1100.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 28.dp), Arrangement.spacedBy(12.dp)) {
        T("Sample logins", size = S.title, heading = true); Wrap { Tag("OTP $CODE", Tone.Warn); Tag("Password $PASSWORD", Tone.Warn) }
        Muted("Press a person to fill in their number, then press Sign in. All of them are invented.")
        ShowList(got) { all -> Stack(12) { KINDS.forEach { (name, kinds) -> T(name, Modifier.padding(top = 6.dp), w = 6, heading = true)
            Tiles(all.filter { kind(it) in kinds }.sortedWith(compareBy({ kinds.indexOf(kind(it)) }, { it.s("phone") })), 280.dp, 10) { p -> val h = hat(p); val number = tidy(p.s("phone")); val chosen = number == phone
                Row(Modifier.fillMaxWidth().lift(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).then(if (chosen) Modifier.border(2.dp, C.brand, RoundedCornerShape(18.dp)) else Modifier).clickable(on, role = Role.Button) { use(p) }.padding(12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Face(p.s("name"), 56.dp); Column { T(p.s("name"), w = 6); Small(when (h["type"]) { "staff" -> ROLE_NAME[h["role"]] ?: ""; "patient" -> "Patient"; else -> "${h["relation"]} of ${h["name"]}" }); Small(number, color = C.ink, w = 5) }
                } }
        } } }
        if (app.canStartEmpty) Card { Across(top = true) { Tile("setup"); Grow(4) { T("Setting up your own hospital?", w = 6); Small("Start with an empty one and follow the setup, as an administrator would.") } }; Btn("Set up a new hospital", Look.Line) { app.launch { app.startEmpty() } } }
    }
}

/** A password is optional. The code sent to the phone always works too. */
@Composable
fun Password(done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var old by typing(); var next by typing()
    Muted("With a password you can sign in without waiting for an OTP. The OTP keeps working too.")
    if (app.me?.yes("password") == true) Field("Old password", old, { old = it }, max = 100, fill = ContentType.Password, secret = true)
    Field("New password", next, { next = it }, "At least 8 characters", max = 100, fill = ContentType.NewPassword, secret = true)
    Send(d, "Save password", next.length >= 8) { d.run("me.password", some("password" to next, "old" to old.ifEmpty { null }), "Password saved") { done() } }
}
