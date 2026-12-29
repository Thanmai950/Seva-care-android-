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

private class Kind(val key: String, val icon: String, val color: Color)
private val KINDS = listOf(Kind("nurse", "bell", C.pink), Kind("pain", "pain", C.red), Kind("water", "water", C.sea), Kind("food", "food", C.gold), Kind("cleaning", "clean", C.teal), Kind("linen", "linen", C.violet), Kind("wheelchair", "wheelchair", C.slate), Kind("billing", "bill", C.green), Kind("insurance", "shield", C.insurer))

/** One press calls the right person to the right bed. */
@Composable
fun Help() {
    val app = LocalApp.current; val got = load("home", app.ofPatient); val d = doer()
    fun ask(kind: String) = d.run("help.ask", obj("patientId" to app.pid, "kind" to kind), tag = kind)
    Page(app.t("helpTitle"), narrow = true) { Show(got) { x ->
        if (x.row("visit") == null) Empty("Once you are checked in, you can call for a nurse, water, cleaning and more from here", "help") else {
            Row(Modifier.fillMaxWidth().lift().clip(ROUND).background(C.bad).clickable(d.busy == null, role = Role.Button) { ask("emergency") }.padding(20.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon("alert", 28.dp, Color.White); T(app.t("emergency"), size = S.title, w = 6, color = Color.White) }
            Tiles(KINDS, 100.dp) { k -> Column(Modifier.lift().clip(ROUND).clickable(d.busy == null, role = Role.Button) { ask(k.key) }.heightIn(min = 128.dp).padding(horizontal = 6.dp, vertical = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Tile(k.icon, k.color, true); T(app.t(k.key), w = 5, align = TextAlign.Center) } }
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
