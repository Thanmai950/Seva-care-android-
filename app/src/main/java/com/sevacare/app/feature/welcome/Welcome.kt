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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.sp
import com.sevacare.app.feature.life.OpenRecord
import com.sevacare.app.feature.patient.Doctors
import com.sevacare.app.shared.ROOM_NAME

/** What anyone sees before signing in: the hospital, its doctors, rooms and rates. */
private val STORY = listOf(listOf("Today", "Doctor visit", "doctor", C.brand), listOf("2021", "COVID vaccine", "shield", C.green), listOf("2009", "Broken arm, healed", "bed", C.insurer), listOf("1996", "Born, 2.9 kg", "family", C.sea))
private class Give(val icon: String, val color: Color, val title: String, val text: String)
private val GIVES = listOf(
    Give("care", C.pink, "Health since birth", "Vaccines, visits, tests and papers from every hospital in one line, from the day you were born"),
    Give("clock", C.brand, "Know what happens next", "See the step you are on, who you are waiting for and how long it should take"),
    Give("shield", C.insurer, "Insurance without running around", "Add your papers once. See what is covered, what is not, and why"),
    Give("family", C.sea, "Family can follow along", "Children, parents and helpers each see only what the patient allows"),
)

/** The front door: what the app does, the hospital's doctors and rooms, and the ways in. */
@Composable
fun Welcome() {
    val app = LocalApp.current; var at by typing(""); var menu by remember { mutableStateOf(false) }; val i = app.info; val wide = wideScreen; val sign = { at = "signin" }
    when (at) { "signin" -> return SignIn { at = "" }; "record" -> { BackHandler { at = "" }; return OpenRecord { at = "" } } }
    Column(Modifier.fillMaxSize().background(C.floor).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().drawBehind { bow(C.brand) }.padding(horizontal = if (wide) 40.dp else 16.dp).padding(bottom = 34.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Logo(42.dp); T(i?.s("hospital") ?: "", Modifier.weight(1f), S.lead, 6, Color.White, lines = 2); IconBtn("globe", "Change language", Color.White, Modifier.background(C.brandDark, CONTROL)) { menu = true }; Btn("Sign in", Look.Line, press = sign) }
            @Composable fun words(m: Modifier) = Column(m.padding(vertical = 14.dp), Arrangement.spacedBy(14.dp)) {
                T("One app for your health, from birth to today", size = if (wide) 46.sp else S.head, color = Color.White, heading = true); T("Book a doctor, follow every step at the hospital, pay the bill and keep each report for life.", size = S.lead, color = C.onBrand)
                Wrap(10) { Btn("Book a doctor", Look.Line, "calendar", press = sign); Btn("Track my visit", Look.Plain, dark = true, press = sign) }
            }
            if (wide) Row(verticalAlignment = Alignment.CenterVertically) { words(Modifier.weight(1f)); Scene(Modifier.weight(1f)) } else { words(Modifier); Scene(Modifier) }
        }
        Column(Modifier.padding(horizontal = if (wide) 40.dp else 16.dp, vertical = 24.dp), Arrangement.spacedBy(28.dp)) {
            app.infoError?.let { Notice(it) }
            CompositionLocalProvider(LocalRoom provides if (wide) 840.dp else 360.dp) {
                Tiles(GIVES, 250.dp, 14) { g -> Column(Modifier.lift().padding(18.dp), Arrangement.spacedBy(10.dp)) { Tile(g.icon, g.color, true); Lead(g.title); Muted(g.text) } }
                if (i != null) { val doctors = i.rows("doctors"); val rooms = i.rows("rooms")
                    if (doctors.isNotEmpty()) Stack(12) { T("Our doctors", size = S.title, heading = true); Doctors(doctors) { sign() } }
                    Columns({ if (rooms.isNotEmpty()) Section("Rooms and daily rates") { Rows(rooms) { r -> Item { Tile("bed", C.slate); Grow { T(ROOM_NAME[r["category"]] ?: r.s("category"), w = 6); Small(if (r.n("free") > 0) "${r["free"]} of ${r["total"]} free now" else "Full right now") }; T(rupees(r.n("rate")), w = 6) } } } }, {
                        if (app.has("insurance")) Section("Coming with health insurance?") { Muted("Bring your policy card and a photo ID, or add photos of them in the app before you arrive. For each charge, you will see what the policy covers, what it does not, and why."); Muted("India’s insurance regulator asks insurers to answer the first cashless request within one hour and the final one within three. The app shows both clocks to you and to our insurance desk.") }
                        Card { Across(top = true) { Tile("lock", C.insurer); Grow(4) { Lead("Are you a doctor at another hospital?"); Small("Open a patient’s record with the code they give you.") } }; Btn("Open a record", Look.Plain) { at = "record" } }
                    })
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(C.sky).padding(20.dp).navigationBarsPadding(), Arrangement.spacedBy(8.dp)) {
            Muted(join(i?.get("hospital"), i?.get("address"), i?.get("phone")) + ". " + (if (i?.yes("demo") == true) "This is a sample hospital with invented people and prices. " else "") + "The app is SevaCare.")
            Btn("Staff sign in", Look.Quiet, press = sign); if (!app.fixed) Btn("Choose another hospital", Look.Quiet) { app.otherHospital() }
        }
    }
    if (menu) Sheet("Language", { menu = false }) { Pick("The app’s language", LANGS, app.lang) { app.changeLang(it); menu = false } }
}
/** A doctor, and one person's health from birth to today. A picture, so a screen reader skips it. */
@Composable
private fun Scene(m: Modifier) = Row(m.fillMaxWidth().clearAndSetSemantics {}, Arrangement.Center, Alignment.CenterVertically) {
    Box(Modifier.weight(1f), Alignment.BottomCenter) { Box(Modifier.size(170.dp).background(C.brandDark, CircleShape)); if (LocalApp.current.info?.yes("demo") == true) Face("Dr Meera Nair", 200.dp, true) else Icon("care", 90.dp, C.onBrand, Modifier.padding(bottom = 40.dp)) }
    Column(Modifier.weight(1.15f).widthIn(max = 260.dp).background(Color.White, ROUND).padding(12.dp), Arrangement.spacedBy(9.dp)) { STORY.forEach { (year, what, icon, color) -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(32.dp).background(color as Color, CircleShape), Alignment.Center) { Icon(icon as String, 16.dp, Color.White) }; Column { T(year as String, size = 12.sp, w = 6, color = C.ink2); T(what as String, size = 13.sp, w = 6, color = C.ink, lines = 1) } } } }
}
