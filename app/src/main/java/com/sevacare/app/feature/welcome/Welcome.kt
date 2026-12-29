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
import com.sevacare.app.shared.ROOM_NAME

/** What anyone sees before signing in: the hospital, its doctors, rooms and rates. */
@Composable
fun Welcome() {
    val app = LocalApp.current; var sign by remember { mutableStateOf(false) }; var menu by remember { mutableStateOf(false) }; val i = app.info; val wide = wideScreen
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.background(C.plum)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Mark(); T(i?.s("hospital") ?: "", Modifier.weight(1f), S.lead, 6, Color.White, lines = 2); IconBtn("globe", "Change language", Color.White) { menu = true }; Btn("Sign in", Look.Line) { sign = true } }
            @Composable fun words(m: Modifier) = Column(m.padding(20.dp), Arrangement.spacedBy(20.dp)) { T("One line to follow, from the front door to home", size = if (wide) S.huge else S.head, w = 6, color = Color.White, heading = true); T("See which step you are on, who you are waiting for and what you will pay. Your family can follow along from their own phones.", size = S.lead, color = C.plumSoft); Wrap(12) { Btn("Book a doctor", Look.Line) { sign = true }; Btn("Track my visit", Look.Plain, dark = true) { sign = true } } }
            if (wide) Row(verticalAlignment = Alignment.CenterVertically) { words(Modifier.weight(1f)); Corridor(Modifier.weight(1f)) } else { words(Modifier); Corridor() }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 40.dp), Arrangement.spacedBy(40.dp)) {
            app.infoError?.let { Notice(it) }
            if (i != null) CompositionLocalProvider(LocalRoom provides if (wide) 840.dp else 360.dp) {
                val doctors = i.rows("doctors"); val rooms = i.rows("rooms")
                if (doctors.isNotEmpty()) Section("Our doctors") { Rows(doctors) { d -> Item { Grow { T(d.s("name"), size = S.lead, w = 5); Muted(listOfNotNull(d["dept"], d["title"]).joinToString(". ")); if (d.texts("days").isNotEmpty()) Small(hoursLine(d)) }; Btn("Book", Look.Plain, a11y = "Book ${d["name"]}") { sign = true } } } }
                Columns({ if (rooms.isNotEmpty()) Section("Rooms and daily rates") { Rows(rooms) { r -> Item { Grow { T(ROOM_NAME[r["category"]] ?: r.s("category"), w = 5); Small(if (r.n("free") > 0) "${r["free"]} of ${r["total"]} free now" else "Full right now") }; T(rupees(r.n("rate")), w = 6) } } } },
                    { if (app.has("insurance")) Section("Coming with health insurance?") { Muted("Bring your policy card and a photo ID, or add photos of them in the app before you arrive. For each charge, you will see what the policy covers, what it does not, and why."); Muted("India’s insurance regulator asks insurers to answer the first cashless request within one hour and the final one within three. The app shows both clocks to you and to our insurance desk.") } })
            }
        }
        Column(Modifier.fillMaxWidth().background(C.floor).padding(20.dp).navigationBarsPadding(), Arrangement.spacedBy(8.dp)) {
            Muted(join(i?.get("hospital"), i?.get("address"), i?.get("phone")) + ". " + (if (i?.yes("demo") == true) "This is a sample hospital with invented people and prices. " else "") + "The app is SevaCare.")
            Btn("Staff sign in", Look.Quiet) { sign = true }; if (!app.fixed) Btn("Choose another hospital", Look.Quiet) { app.otherHospital() }
        }
    }
    if (sign) Sheet("Sign in", { sign = false }) { SignIn() }
    if (menu) Sheet("Language", { menu = false }) { Pick("The app’s language", LANGS, app.lang) { app.changeLang(it); menu = false } }
}
