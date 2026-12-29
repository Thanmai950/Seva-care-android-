package com.sevacare.app.feature.shell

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
import androidx.compose.foundation.shape.CircleShape
import com.sevacare.app.shared.STAFF_GUIDE

private val WORK = mapOf("vitals.add" to "Readings", "note.add" to "Note", "dose.give" to "Dose given", "task.done" to "Task done")

@Composable
private fun Strip(tone: Tone, icon: String, card: Boolean = false, content: @Composable RowScope.() -> Unit) = CompositionLocalProvider(LocalPale provides true, LocalWall provides false) { Row(Modifier.fillMaxWidth().clip(if (card) CARD else androidx.compose.ui.graphics.RectangleShape).background(tone.back).padding(start = 16.dp, end = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Icon(icon, 20.dp, tone.fore); content() } }

/** Says plainly when the screen is old, and what is still waiting to be sent. */
@Composable
fun Connection() {
    val app = LocalApp.current; var open by remember { mutableStateOf(false) }
    val since = app.offlineSince; val failed = app.waiting.count { it.failed != null }; val tone = if (failed > 0) Tone.Bad else Tone.Warn
    if (since != null || app.waiting.isNotEmpty()) Strip(tone, if (since != null) "offline" else "alert") {
        Column(Modifier.weight(1f).padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) { T(if (since != null) app.t("offlineAt", "x" to clockTime(since)) else if (failed > 0) app.t("notSent", "x" to failed) else app.t("sending"), w = 5, color = tone.fore); if (since != null && app.waiting.isNotEmpty()) Small(app.t("toSend", "x" to app.waiting.size), color = tone.fore) }
        if (app.waiting.isNotEmpty()) Btn(app.t("see"), Look.Quiet) { open = true } else Btn(app.t("tryAgain"), Look.Quiet) { app.refresh() }
    }
    if (open) Sheet(app.t("savedHere"), { open = false }) {
        app.waiting.forEach { x -> val i = Row(x.input); Stack(8) {
            Across { T(WORK[x.name] ?: x.name, Modifier.weight(1f), w = 6); Small(clockTime(x.at)) }
            i["text"]?.let { T(it) }; if (x.name == "vitals.add") T(readingsLine(i))
            if (x.failed != null) { Notice(x.failed); Sure("Remove from this list", "Yes, remove it", Look.Plain) { app.dismiss(x.id) } } else Small("Waiting for the internet")
        } }
    }
}

@Composable
fun Guide(close: () -> Unit) {
    val app = LocalApp.current; val h = app.hat ?: return
    val lines = when { !h.isStaff -> listOf("g1", "g2", "g3").map { app.t(it) }; h.role == "support" -> listOf("gs1", "gs2", "gs3").map { app.t(it) }; else -> STAFF_GUIDE[h.role] ?: emptyList() }
    Sheet(app.t("howItWorks"), close) {
        Column { lines.forEachIndexed { i, x -> val last = i == lines.lastIndex; Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) {
            Box(Modifier.width(28.dp).fillMaxHeight(), Alignment.TopCenter) { if (!last) Box(Modifier.width(3.dp).fillMaxHeight().background(C.rail)); Box(Modifier.size(28.dp).clip(CircleShape).background(if (last) C.sun else C.brand), Alignment.Center) { Small("${i + 1}", color = if (last) C.ink else Color.White, w = 6) } }
            T(x, Modifier.weight(1f).padding(top = 2.dp, bottom = 24.dp))
        } } }
        Btn(app.t("gotIt"), full = true, press = close)
    }
}
/** Offered once for each kind of person on each phone, and always there in the account menu. */
@Composable
fun FirstTime(open: () -> Unit) {
    val app = LocalApp.current; val key = app.hat?.let { it.role ?: it.type } ?: return
    if (key !in app.seenGuide) Box(Modifier.fillMaxWidth().background(if (wideScreen) C.floor else C.brand).padding(start = 12.dp, end = 12.dp, top = if (wideScreen) 12.dp else 0.dp, bottom = 8.dp)) { Strip(Tone.Warn, "help", true) { T(app.t("newHere"), Modifier.weight(1f).padding(vertical = 8.dp), w = 5, color = Tone.Warn.fore); Btn(app.t("showMe"), Look.Quiet) { app.hideGuide(key); open() }; IconBtn("close", app.t("gotIt")) { app.hideGuide(key) } } }
}
