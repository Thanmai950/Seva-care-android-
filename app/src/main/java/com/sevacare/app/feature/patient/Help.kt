package com.sevacare.app.feature.patient

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.ui.platform.LocalContext

private val KINDS = listOf("nurse" to "bell", "pain" to "pain", "water" to "water", "food" to "food", "cleaning" to "clean", "linen" to "linen", "wheelchair" to "wheelchair", "billing" to "bill", "insurance" to "shield")

/** One press calls the right person to the right bed. */
@Composable
fun Help() {
    val app = LocalApp.current; val context = LocalContext.current; val got = load("home", app.ofPatient); val d = doer()
    fun ask(kind: String) = d.run("help.ask", obj("patientId" to app.pid, "kind" to kind), tag = kind)
    Page(app.t("help"), sub = app.t("helpSub")) { Show(got) { x -> val here = x.row("visit") != null
        Columns({
            Ticket { if (here) CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides C.bad) { Row(Modifier.fillMaxWidth().clip(PILL).background(C.badTile).clickable(d.busy == null, role = Role.Button) { ask("emergency") }.heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon("alert", 24.dp); T(app.t("emergency"), Modifier.weight(1f, false), S.lead, 6) } } else Lead(app.info?.s("hospital") ?: "")
                app.info?.get("phone")?.let { Btn(app.t("callDesk"), icon = "phone", full = true) { dial(context, it) } } }
            Card(press = { app.go("emergency") }) { Across { Tile("ambulance", red = true); Grow { T(app.t("ambulance"), w = 6); Small(app.t("sosSub")) }; Icon("right", 18.dp, C.ink2) } }
            x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Rows(it) { t -> HelpState(t, Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) } }
            Problem(d)
            if (here) Stack(12) { T(app.t("helpTitle"), Modifier.padding(start = 4.dp), 18.sp, heading = true)
                Tiles(KINDS, 140.dp) { (kind, icon) -> Column(Modifier.heightIn(min = 112.dp).lift(CARD).clip(CARD).background(Color.White).clickable(d.busy == null, role = Role.Button) { ask(kind) }.padding(16.dp), Arrangement.SpaceBetween) { Tile(icon); Spacer(Modifier.height(12.dp)); T(app.t(kind), w = 6) } } }
            else Notice("Once you are checked in, you can call for a nurse, water, cleaning and more from here", Tone.Good, "help")
        }, { Section(app.t("questions")) { Column { QUESTIONS.forEachIndexed { i, q -> var open by remember { mutableStateOf(false) }; if (i > 0) Hair()
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.semantics { stateDescription = if (open) "Open" else "Closed" }.padding(vertical = 14.dp)) { Across { T(app.t("q_$q"), Modifier.weight(1f), w = 6); Icon("right", 18.dp, C.ink2, Modifier.rotate(if (open) 90f else 0f)) }; if (open) Muted(app.t("a_$q"), Modifier.padding(top = 8.dp, end = 24.dp)) } } } } })
    } }
}
private val QUESTIONS = listOf("token", "report", "insurance")
/** One request for help and how far it has come. */
@Composable
fun HelpState(t: Row, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    Across(modifier.heightIn(min = 48.dp)) { Dot(t["role"]); Grow { T(app.t(t.s("kind")), w = 5); Small(app.t(when (t["status"]) { "open" -> "asked"; "taken" -> "coming"; else -> "finished" }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }; Small(clockTime(t.num("done_at") ?: t.num("taken_at") ?: t.n("created_at"))) }
}
