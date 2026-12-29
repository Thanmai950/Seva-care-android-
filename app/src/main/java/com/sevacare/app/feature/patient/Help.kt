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

private val KINDS = listOf("nurse" to "bell", "pain" to "pain", "water" to "water", "food" to "food", "cleaning" to "clean", "linen" to "linen", "wheelchair" to "wheelchair", "billing" to "bill", "insurance" to "shield")

/** One press calls the right person to the right bed. */
@Composable
fun Help() {
    val app = LocalApp.current; val got = load("home", app.ofPatient); val d = doer()
    fun ask(kind: String) = d.run("help.ask", obj("patientId" to app.pid, "kind" to kind), tag = kind)
    Page(app.t("helpTitle"), narrow = true) { Show(got) { x ->
        if (x.row("visit") == null) Empty("Once you are checked in, you can call for a nurse, water, cleaning and more from here", "help") else {
            Row(Modifier.fillMaxWidth().clip(CARD).background(C.bad).clickable(d.busy == null, role = Role.Button) { ask("emergency") }.padding(20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Icon("alert", 28.dp, Color.White); T(app.t("emergency"), size = S.title, w = 6, color = Color.White) }
            Tiles(KINDS, 140.dp) { (k, icon) -> Panel(press = { if (d.busy == null) ask(k) }, modifier = Modifier.heightIn(min = 92.dp)) { Icon(icon, 26.dp, C.plum); T(app.t(k), w = 5) } }
            Problem(d); x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Card { it.forEach { t -> HelpState(t) } } }
        }
    } }
}
/** One request for help and how far it has come. */
@Composable
fun HelpState(t: Row) {
    val app = LocalApp.current
    Across(Modifier.heightIn(min = 48.dp)) { Dot(t["role"]); Grow { T(app.t(t.s("kind")), w = 5); Small(app.t(when (t["status"]) { "open" -> "asked"; "taken" -> "coming"; else -> "finished" }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }; Small(clockTime(t.num("done_at") ?: t.num("taken_at") ?: t.n("created_at"))) }
}
