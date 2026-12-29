package com.sevacare.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*

private class Station(val step: Row, val color: Color, val from: Color?, val right: Boolean, val bend: Boolean)

/**
 * The line on the floor. Finished steps run straight in their department's colour, the line turns
 * at the step happening now, and the part still to walk is pale.
 */
@Composable
fun JourneyLine(steps: List<Row>) {
    val app = LocalApp.current; var all by remember { mutableStateOf(false) }
    // Steps can finish out of order, because departments work side by side.
    val past = steps.filter { it["status"] == "done" }.sortedBy { it.n("done_at") }
    val fold = past.size > 3 && past.size < steps.size
    val list = (if (fold && !all) past.takeLast(1) else past) + steps.filter { it["status"] == "active" } + steps.filter { it["status"] == "waiting" }
    fun color(x: Row) = if (x["status"] == "waiting") C.rail else C.of(x["holder"])
    val stations = list.mapIndexed { i, x -> Station(x, color(x), list.getOrNull(i - 1)?.let(::color), x["status"] != "done", i > 0 && x["status"] != "done" && list[i - 1]["status"] == "done") }
    Column {
        if (fold) Row(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { all = !all }.padding(start = 58.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon("check", 18.dp, C.good); T(app.t("stepsDone", "x" to past.size), w = 5, color = C.ink2) }
        stations.forEachIndexed { i, x -> StationRow(x, i == stations.lastIndex) }
    }
}
@Composable
private fun StationRow(s: Station, last: Boolean) {
    val app = LocalApp.current; val x = s.step; val status = x["status"]
    Row(Modifier.height(IntrinsicSize.Min).heightIn(min = 48.dp)) {
        Canvas(Modifier.width(58.dp).fillMaxHeight()) {
            val u = density; val cx = (if (s.right) 40 else 16) * u; val cy = (if (s.bend) 38 else 14) * u
            if (s.from != null) if (s.bend) drawPath(Path().apply { moveTo(16 * u, 0f); lineTo(16 * u, 4 * u); lineTo(40 * u, 28 * u); lineTo(40 * u, 38 * u) }, s.from, style = Stroke(8 * u, join = StrokeJoin.Round)) else drawLine(s.from, Offset(cx, 0f), Offset(cx, cy), 8 * u)
            if (!last) drawLine(s.color, Offset(cx, cy), Offset(cx, size.height), 8 * u)
            when (status) {
                "active" -> { drawCircle(C.brand, 14 * u, Offset(cx, cy)); drawCircle(Color.White, 10 * u, Offset(cx, cy)); drawCircle(s.color, 5.5f * u, Offset(cx, cy)) }
                "waiting" -> { drawCircle(C.soft, 9 * u, Offset(cx, cy)); drawCircle(Color.White, 7 * u, Offset(cx, cy)) }
                else -> { drawCircle(s.color, 10 * u, Offset(cx, cy)); drawCircle(Color.White, 6 * u, Offset(cx, cy)) }
            }
        }
        Column(Modifier.padding(top = if (s.bend) 24.dp else 2.dp, bottom = 18.dp), Arrangement.spacedBy(4.dp)) {
            T(app.t(stepWord(x.s("key"))), size = if (status == "active") S.lead else S.body, w = if (status == "active") 6 else 5, color = if (status == "waiting") C.ink2 else C.ink)
            if (status == "done") { val m = if (x.n("done_at") > 0 && x.n("started_at") > 0) Math.round((x.n("done_at") - x.n("started_at")) / 60_000.0) else 0; Small(whenShort(x.n("done_at")) + if (m in 2..2879) ", ${app.span(m)}" else "") }
            if (status == "active") { Muted(app.t("h_${x["holder"]}")); if (x["holder"] != "family" && x.n("limit_min") > 0) Wait(x.n("started_at"), x.n("limit_min")) }
        }
    }
}
