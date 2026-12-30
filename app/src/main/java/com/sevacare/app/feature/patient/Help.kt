package com.sevacare.app.feature.patient

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.ui.platform.LocalContext

private val KINDS = listOf("nurse" to "bell", "pain" to "pain", "water" to "water", "food" to "food", "cleaning" to "clean", "linen" to "linen", "wheelchair" to "wheelchair", "billing" to "bill", "insurance" to "shield")

/** One press calls the right person to the right bed. */
@Composable
fun Help() {
    val app = LocalApp.current; val context = LocalContext.current; val got = load("home", app.ofPatient); val d = doer()
    fun ask(kind: String) = d.run("help.ask", obj("patientId" to app.pid, "kind" to kind), tag = kind)
    Page(app.t("help"), kick = app.info?.s("hospital"), sub = app.t("helpSub")) { Show(got) { x ->
        if (x.row("visit") == null) Empty("Once you are checked in, you can call for a nurse, water, cleaning and more from here", "help") else {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides C.warn) { Row(Modifier.fillMaxWidth().clip(CARD).background(C.coral).clickable(d.busy == null, role = Role.Button) { ask("emergency") }.heightIn(min = 60.dp).padding(horizontal = 20.dp, vertical = 14.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon("alert", 24.dp); T(app.t("emergency"), Modifier.weight(1f, false), S.lead, 6) } }
            x.rows("tasks").takeIf { it.isNotEmpty() }?.let { Rows(it) { t -> HelpState(t, Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) } }
            Section(app.t("helpTitle")) { Rows(KINDS) { (kind, icon) -> Item({ ask(kind) }, on = d.busy == null) { Tile(icon); T(app.t(kind), Modifier.weight(1f), w = 5); Box(Modifier.background(C.brand, CARD).padding(horizontal = 14.dp, vertical = 5.dp).clearAndSetSemantics {}) { T(app.t("askNow"), size = S.small, w = 6, color = androidx.compose.ui.graphics.Color.White) } } } }
            Problem(d)
        }
        app.info?.get("phone")?.let { Btn(app.t("callDesk"), Look.Line, "phone", full = true) { dial(context, it) } }
    } }
}
/** One request for help and how far it has come. */
@Composable
fun HelpState(t: Row, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    Across(modifier.heightIn(min = 48.dp)) { Dot(t["role"]); Grow { T(app.t(t.s("kind")), w = 5); Small(app.t(when (t["status"]) { "open" -> "asked"; "taken" -> "coming"; else -> "finished" }), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }; Small(clockTime(t.num("done_at") ?: t.num("taken_at") ?: t.n("created_at"))) }
}
