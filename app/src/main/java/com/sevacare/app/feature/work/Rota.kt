package com.sevacare.app.feature.work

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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.sevacare.app.shared.ROLE_NAME

private val SHORT = mapOf("morning" to "Morn", "evening" to "Eve", "night" to "Night", "off" to "Off")

/** The week for everyone who works here. An administrator chooses a person to plan their days. */
@Composable
fun Rota() {
    val app = LocalApp.current; val wide = roomy; var from by typing(if (wide) monday(today()) else today()); val got = load("rota.week", obj("from" to from)); val edit = app.role == "admin"; var who by remember { mutableStateOf<Row?>(null) }; val across = rememberScrollState()
    Page("Rota", kick = "The week", sub = got.row?.rows("people")?.let { l -> "${l.count { it.yes("onDuty") }} of ${l.size} on duty now" }, aside = { Stepper("Week", dateLabel(from).substringAfter(", ")) { from = dayPlus(from, 7L * it) } }) { Show(got) { x -> val days = x.texts("days"); val name = if (wide) 200.dp else 140.dp; val cell = if (wide) maxOf(68.dp, (LocalRoom.current - 72.dp - name) / 7) else 68.dp
        // The names stay in place while the days move sideways.
        Block { Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) { Column(Modifier.width(name)) { Spacer(Modifier.height(48.dp)); x.rows("people").forEach { p -> val duty = p.yes("onDuty"); Hair(); Row(Modifier.fillMaxWidth().height(64.dp).then(if (edit) Modifier.clickable(onClickLabel = "Plan the week", role = Role.Button) { who = p } else Modifier), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Dot(p["role"]); Column { T(p.s("name"), w = 6, lines = 1); Small(if (duty) "On duty now" else ROLE_NAME[p["role"]] ?: "", color = if (duty) C.good else C.ink2, w = if (duty) 5 else 4, lines = 1) } } } }
            Column(Modifier.weight(1f).horizontalScroll(across)) { Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) { days.forEach { day -> val now = day == today(); Small(dateLabel(day).replace(",", ""), Modifier.width(cell).padding(horizontal = 2.dp), if (now) C.ink else C.ink2, if (now) 6 else 4, TextAlign.Center) } }
                x.rows("people").forEach { p -> Box(Modifier.width(cell * days.size).height(1.dp).background(C.hair)); Row(Modifier.height(64.dp), verticalAlignment = Alignment.CenterVertically) { days.forEach { day ->
                    val s = p.rows("shifts").find { it["day"] == day }?.get("shift"); val away = p.rows("away").any { it.s("from") <= day && it.s("to") >= day }
                    val (text, back, fore) = when { away -> Triple("Leave", C.warnSoft, C.warn); s == null -> Triple("–", Color.Transparent, C.ink3); s == "off" -> Triple("Off", Color.Transparent, C.ink3); s == "night" -> Triple("Night", C.brand, Color.White); s == "evening" -> Triple("Eve", C.onBrand, C.ink); else -> Triple(SHORT[s] ?: "", C.goodSoft, C.brand) }
                    Box(Modifier.width(cell).padding(2.dp).clip(RoundedCornerShape(10.dp)).background(back).padding(vertical = 8.dp).semantics { contentDescription = "${dateLabel(day)}, ${if (s == null && !away) "nothing planned" else text}" }, Alignment.Center) { Small(text, Modifier.clearAndSetSemantics {}, fore, 5) }
                } } } } } }
        if (edit) Small("Choose a person to plan their week.")
    } }
    who?.let { p -> Sheet(p.s("name"), { who = null }) { val d = doer(); val all = got.row?.texts("days") ?: emptyList(); var days by remember { mutableStateOf(all.filter { it >= today() }) }; var shift by typing("morning"); var area by typing()
        Checks("Days", all.map { it to dateLabel(it) }, days) { days = it }; Pick("Shift", listOf("morning" to "Morning", "evening" to "Evening", "night" to "Night", "off" to "Day off"), shift) { shift = it }; if (shift != "off") Field("Where (optional)", area, { area = it }, "For example General ward")
        Send(d, "Save", days.isNotEmpty()) { d.run("rota.set", obj("userId" to p.id, "days" to days, "shift" to shift, "area" to if (shift == "off") "" else area), "Rota saved") { who = null } } } }
}
