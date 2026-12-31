package com.sevacare.app.feature.welcome

import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.CircleShape
import com.sevacare.app.feature.emergency.Sos
import com.sevacare.app.feature.life.OpenRecord
import com.sevacare.app.shared.ROOM_NAME

private class Door(val key: String, val icon: String, val title: String, val text: String, val way: String)
private val DOORS = listOf(Door("patient", "user", "Patient & Family", "Home, Book, Records, Bill, Help", "OTP"), Door("care", "doctor", "Doctor, Nurse & Ward", "Patients, Chart, Tasks, Rota", "Password"), Door("desk", "staff", "Desk, Billing, Lab & Admin", "Operations, Claims, Board & Setup", "Password"))
private val PARTS = listOf("wards" to "Beds", "theatre" to "Theatre", "blood" to "Blood", "pharmacy" to "Pharmacy", "lab" to "Lab", "insurance" to "Insurance", "ambulance" to "Ambulance")
private val GAINS = listOf(Triple("clock", "Live token", "See how many people are ahead"), Triple("file", "Reports on your phone", "Blood tests, X-rays and scans"), Triple("calendar", "Book a doctor", "See the free days at any hour"))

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
    if (at == "record") { BackHandler { at = "" }; return CompositionLocalProvider(LocalRoom provides if (wide) 840.dp else 360.dp) { OpenRecord(shared.first, shared.second) { at = "" } } }
    if (at == "sos") { BackHandler { at = "" }; return CompositionLocalProvider(LocalRoom provides if (wide) 840.dp else 360.dp) { Sos { at = "" } } }
    val signing = at != "about"; if (!signing) BackHandler { at = "" }
    if (wide) return Row(Modifier.fillMaxSize().background(C.canvas)) {
        Column(Modifier.weight(.45f).fillMaxHeight().wall().verticalScroll(rememberScrollState()).padding(32.dp), Arrangement.spacedBy(28.dp)) { OnWall {
            Place()
            Column(Modifier.widthIn(max = 460.dp).padding(vertical = 20.dp), Arrangement.spacedBy(14.dp)) { T("One workspace for every hospital role", size = 30.sp, heading = true); T("Sign in with a mobile OTP or a password, or open a shared patient record with its code.", size = S.lead, color = C.onBrand) }
            Tiles(GAINS, 130.dp) { (icon, name, text) -> Column(Modifier.background(Color.White.copy(alpha = .09f), CARD).border(1.dp, Color.White.copy(alpha = .12f), CARD).padding(14.dp), Arrangement.spacedBy(4.dp)) { Icon(icon, 22.dp, C.sun); T(name, size = 14.sp, w = 6); Small(text) } }
            Small(place(app))
        } }
        CompositionLocalProvider(LocalRoom provides room, LocalPale provides true) { val scroll = rememberScrollState(); Column(Modifier.weight(.55f).fillMaxHeight().verticalScroll(scroll).imePadding().padding(32.dp), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) { Column(Modifier.widthIn(max = 560.dp), Arrangement.spacedBy(20.dp)) {
            Segments("The app’s language", LANGS, app.lang) { app.changeLang(it) }
            app.infoError?.let { Notice(it) }; Help108 { at = "sos" }; SignIn(way, { way = it }, door, scroll, record); About { enter("patient") }; Other()
        } } }
    }
    val scroll = remember(signing) { ScrollState(0) }
    Column(Modifier.fillMaxSize().drawWithContent { drawRect(C.canvas); drawRect(C.brand, size = size.copy(height = size.height / 3)); drawContent() }.verticalScroll(scroll).imePadding()) {
        Column(Modifier.fillMaxWidth().wall().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 20.dp), Arrangement.spacedBy(16.dp)) { OnWall {
            Across { if (!signing) IconBtn("back", "Back", modifier = Modifier.background(well, CircleShape)) { at = "" }; Box(Modifier.weight(1f)) { Place() }; Lang() }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { T(if (signing) "Welcome" else app.info?.s("hospital") ?: "SevaCare", size = 27.sp, heading = true); T(if (signing) "Patients, family, doctors and staff all sign in here" else "One system for patients, care teams and leadership", color = C.onBrand) }
        } }
        Column(Modifier.fillMaxWidth().background(C.canvas, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).navigationBarsPadding().padding(horizontal = 20.dp).padding(top = 22.dp, bottom = 20.dp), Arrangement.spacedBy(16.dp)) { app.infoError?.let { Notice(it) }
            Help108 { at = "sos" }
            if (signing) { SignIn(way, { way = it }, door, scroll, record); Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Btn("About ${app.info?.s("hospital") ?: "this hospital"}", Look.Quiet) { at = "about" }; Other() } }
            else {
                Stack(10) { Small("Enter as", Modifier.semantics { heading() }); Rows(DOORS) { x -> Item({ enter(x.key, if (x.way == "OTP") "code" else "password") }) { Tile(x.icon); Grow { T(x.title, size = 16.sp, w = 6); Small(x.text) }; Tag(x.way, if (x.way == "OTP") Tone.Good else Tone.Plain) } } }
                Stack(10) { Small("What this hospital uses", Modifier.semantics { heading() }); Wrap { PARTS.forEach { (k, name) -> val on = app.has(k); Box(Modifier.background(if (on) C.mint else C.deep, PILL).padding(horizontal = 16.dp, vertical = 7.dp)) { T("$name: ${if (on) "On" else "Off"}", size = S.small, w = 6, color = if (on) C.brand else C.ink2) } } } }
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Btn("Continue to Sign In", icon = "ahead", after = true, full = true) { enter() }; Btn("Open a record with a code", Look.Quiet) { record("", "") } }
                About { enter("patient") }; Small(place(app))
            } }
    }
}
private fun place(app: Session): String { val i = app.info; return join(i?.get("hospital"), i?.get("address"), i?.get("phone")) + if (i?.yes("demo") == true) ". This is a sample hospital with invented people and prices." else "" }
/** An emergency does not wait for a sign-in. */
@Composable private fun Help108(open: () -> Unit) { val app = LocalApp.current; Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) { Btn(app.t("sos"), Look.Danger, "ambulance", modifier = Modifier.weight(1f).fillMaxHeight(), press = open); Btn(app.t("bookLater"), Look.Line, "calendar", modifier = Modifier.weight(1f).fillMaxHeight(), press = open) } }
@Composable private fun Other() { val app = LocalApp.current; if (!app.fixed) Btn("My hospital has its own address", Look.Quiet) { app.otherHospital() } }
/** The hospital this app opens on. */
@Composable private fun Place() { val app = LocalApp.current; Row(Modifier.heightIn(min = 40.dp).background(Color.White.copy(alpha = .08f), PILL).border(1.dp, Color.White.copy(alpha = .22f), PILL).padding(start = 10.dp, end = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon("mark", 20.dp, Color.White); T(app.info?.s("hospital") ?: "SevaCare", w = 6, lines = 1) } }
/** The four languages, behind one small button. */
@Composable private fun Lang() { val app = LocalApp.current; var open by remember { mutableStateOf(false) }
    Row(Modifier.heightIn(min = 40.dp).clip(PILL).border(1.dp, Color.White.copy(alpha = .22f), PILL).clickable(role = Role.DropdownList, onClickLabel = "The app’s language") { open = true }.padding(horizontal = 14.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Icon("globe", 18.dp, C.onBrand); T(LANGS.first { it.first == app.lang }.second, size = 14.sp, w = 6) }
    if (open) Sheet("The app’s language", { open = false }) { Rows(LANGS) { (k, name) -> Item({ app.changeLang(k); open = false }) { T(name, Modifier.weight(1f), w = 6); if (k == app.lang) Icon("check", 20.dp, C.brand) } } } }
/** The emerald ground, with faint rings in its corner. */
private fun Modifier.wall() = background(C.brand).drawWithContent { clipRect { rings() }; drawContent() }
/** The hospital's doctors, rooms and rates, for anyone. */
@Composable
private fun About(book: () -> Unit) {
    val app = LocalApp.current; val i = app.info ?: return; val rooms = i.rows("rooms"); val doctors = i.rows("doctors")
    if (doctors.isNotEmpty()) Section("Our doctors") { Rows(doctors) { x -> Item { Face(x.s("name")); Grow { T(x.s("name"), w = 6); Small(join(x["dept"], x.texts("days").takeIf { it.isNotEmpty() }?.let { hoursLine(x) })) }; Btn("Book", Look.Line, a11y = "Book ${x["name"]}", press = book) } } }
    if (rooms.isNotEmpty()) Section("Rooms and daily rates") { Rows(rooms) { r -> Item { Tile("bed"); Grow { T(ROOM_NAME[r["category"]] ?: r.s("category"), w = 5); Small(if (r.n("free") > 0) "${r["free"]} of ${r["total"]} free now" else "Full right now") }; T(rupees(r.n("rate")), w = 6) } } }
    if (app.has("insurance")) Section("Coming with health insurance?") { Muted("Bring your policy card and a photo ID, or add photos of them in the app before you arrive. For each charge, you will see what the policy covers, what it does not, and why."); Muted("India’s insurance regulator asks insurers to answer the first cashless request within one hour and the final one within three. The app shows both clocks to you and to our insurance desk.") }
}
