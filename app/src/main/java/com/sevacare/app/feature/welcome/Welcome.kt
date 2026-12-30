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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.CircleShape
import com.sevacare.app.feature.life.OpenRecord
import com.sevacare.app.shared.ROOM_NAME

private class Door(val key: String, val icon: String, val title: String, val text: String, val way: String)
private val DOORS = listOf(Door("patient", "user", "Patient & Family", "Home, Bill, Health, Help, Family", "OTP"), Door("care", "doctor", "Doctor, Nurse & Ward", "Patients, Chart, Tasks, Rota", "Password"), Door("desk", "staff", "Desk, Billing, Lab & Admin", "Operations, Claims, Board & Setup", "Password"))
private val PARTS = listOf("wards" to "Beds", "theatre" to "Theatre", "blood" to "Blood", "pharmacy" to "Pharmacy", "lab" to "Lab", "insurance" to "Insurance")
private val BEAT = listOf(0f to 46f, 105f to 46f, 122f to 18f, 139f to 72f, 157f to 4f, 175f to 66f, 191f to 46f, 390f to 46f)

/**
 * What anyone sees before signing in. A phone opens on the sign-in, with the hospital one press away.
 * A big screen shows both at once: the hospital on the left, the sign-in on the right.
 */
@Composable
fun Welcome() {
    val app = LocalApp.current; var at by typing(""); var door by typing(""); var way by typing("code"); var shared by remember { mutableStateOf("" to "") }; val wide = wideScreen
    fun enter(as_: String = "", by: String = "code") { door = as_; way = by; at = "" }
    val record = { code: String, who: String -> shared = code to who; at = "record" }
    val room = if (wide) 520.dp else 360.dp
    if (at == "record") { BackHandler { at = "" }; return CompositionLocalProvider(LocalTop provides if (wide) null else ({ Spacer(Modifier.height(12.dp)) }), LocalRoom provides if (wide) 840.dp else 360.dp) { OpenRecord(shared.first, shared.second) { at = "" } } }
    val signing = at != "about"; if (!signing) BackHandler { at = "" }
    if (wide) return Row(Modifier.fillMaxSize().background(C.floor)) {
        Column(Modifier.weight(.42f).fillMaxHeight().beat(.32f).padding(28.dp), Arrangement.SpaceBetween) { OnWall {
            Beside(12) { Logo(); Column { T("SevaCare", size = S.lead, w = 6); Small(app.info?.s("hospital") ?: "") } }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Kick("Welcome"); T("One workspace for every hospital role", size = 40.sp, heading = true); T("Sign in with a mobile OTP or a password, or open a shared patient record with its code.", size = S.lead, color = C.onBrand) }
            Small(place(app))
        } }
        CompositionLocalProvider(LocalRoom provides room, LocalPale provides true) { val scroll = rememberScrollState(); Column(Modifier.weight(.58f).fillMaxHeight().verticalScroll(scroll).imePadding().padding(32.dp), Arrangement.spacedBy(24.dp), Alignment.CenterHorizontally) { Column(Modifier.widthIn(max = 560.dp), Arrangement.spacedBy(24.dp)) {
            app.infoError?.let { Notice(it) }; SignIn(way, { way = it }, door, scroll, record); About { enter("patient") }; Other()
        } } }
    }
    val scroll = remember(signing) { ScrollState(0) }
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(scroll).imePadding()) {
        Column(Modifier.fillMaxWidth().heightIn(min = if (signing) 250.dp else 310.dp).beat(if (signing) null else .2f).padding(horizontal = 24.dp).padding(top = 14.dp, bottom = 26.dp), Arrangement.SpaceBetween) { OnWall {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (!signing) IconBtn("back", "Back", modifier = Modifier.background(C.brandDark, CircleShape)) { at = "" }
                Row(Modifier.background(C.brandDark, CARD).padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.size(8.dp).background(C.sun, CircleShape)); T(app.info?.s("hospital") ?: "SevaCare", size = S.small, w = 6, lines = 1) } }
            Column(Modifier.padding(top = 24.dp), Arrangement.spacedBy(4.dp)) { Kick(if (signing) "Welcome" else "Universal hospital ERP"); T(if (signing) "Sign In" else "SevaCare", size = 38.sp, heading = true); T(if (signing) "Patients, family, doctors and staff all sign in here" else "One system for patients, care teams and leadership", color = C.onBrand) }
        } }
        Leaf { app.infoError?.let { Notice(it) }
            if (signing) { SignIn(way, { way = it }, door, scroll, record); Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Btn("About ${app.info?.s("hospital") ?: "this hospital"}", Look.Quiet) { at = "about" }; Other() } }
            else {
                Stack(10) { Small("Enter as", Modifier.semantics { heading() }); Rows(DOORS) { x -> Item({ enter(x.key, if (x.way == "OTP") "code" else "password") }) { Tile(x.icon); Grow { T(x.title, size = 16.sp, w = 6); Small(x.text) }; Tag(x.way, if (x.way == "OTP") Tone.Lime else Tone.Plain) } } }
                Stack(10) { Small("What this hospital uses", Modifier.semantics { heading() }); Wrap { PARTS.forEach { (k, name) -> val on = app.has(k); Box(Modifier.background(if (on) C.brand else well, PILL).padding(horizontal = 16.dp, vertical = 7.dp)) { T("$name: ${if (on) "On" else "Off"}", size = S.small, w = 5, color = if (on) Color.White else C.ink2) } } } }
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Btn("Continue to Sign In", icon = "ahead", after = true, full = true) { enter() }; Btn("Open a record with a code", Look.Quiet) { record("", "") } }
                About { enter("patient") }; Small(place(app))
            } }
    }
}
private fun place(app: Session): String { val i = app.info; return join(i?.get("hospital"), i?.get("address"), i?.get("phone")) + if (i?.yes("demo") == true) ". This is a sample hospital with invented people and prices." else "" }
@Composable private fun Other() { val app = LocalApp.current; if (!app.fixed) Btn("My hospital has its own address", Look.Quiet) { app.otherHospital() } }
@Composable private fun OnWall(content: @Composable () -> Unit) = CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White, LocalWall provides true, LocalPale provides false, content = content)
/** The green ground with a heartbeat drawn across it, `at` this part of its height. */
private fun Modifier.beat(at: Float?) = clip(androidx.compose.ui.graphics.RectangleShape).drawBehind { drawRect(C.brand); rings()
    if (at != null) { val p = Path(); BEAT.forEachIndexed { i, (x, y) -> val a = x / 390f * size.width; val b = size.height * at + y.dp.toPx(); if (i == 0) p.moveTo(a, b) else p.lineTo(a, b) }; drawPath(p, C.sun, .5f, Stroke(2.5.dp.toPx())) } }
/** The hospital's doctors, rooms and rates, for anyone. */
@Composable
private fun About(book: () -> Unit) {
    val app = LocalApp.current; val i = app.info ?: return; val rooms = i.rows("rooms"); val doctors = i.rows("doctors")
    if (doctors.isNotEmpty()) Section("Our doctors") { Rows(doctors) { x -> Item { Face(x.s("name")); Grow { T(x.s("name"), w = 6); Small(join(x["dept"], x.texts("days").takeIf { it.isNotEmpty() }?.let { hoursLine(x) })) }; Btn("Book", Look.Line, a11y = "Book ${x["name"]}", press = book) } } }
    if (rooms.isNotEmpty()) Section("Rooms and daily rates") { Rows(rooms) { r -> Item { Tile("bed"); Grow { T(ROOM_NAME[r["category"]] ?: r.s("category"), w = 5); Small(if (r.n("free") > 0) "${r["free"]} of ${r["total"]} free now" else "Full right now") }; T(rupees(r.n("rate")), w = 6) } } }
    if (app.has("insurance")) Section("Coming with health insurance?") { Muted("Bring your policy card and a photo ID, or add photos of them in the app before you arrive. For each charge, you will see what the policy covers, what it does not, and why."); Muted("India’s insurance regulator asks insurers to answer the first cashless request within one hour and the final one within three. The app shows both clocks to you and to our insurance desk.") }
}
