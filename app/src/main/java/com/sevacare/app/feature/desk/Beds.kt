package com.sevacare.app.feature.desk

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.foundation.shape.CircleShape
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

/** Every bed in the hospital, ward by ward, as it is right now. */
@Composable
fun Beds() {
    val got = load("beds"); val all = got.rows
    val dirt = all.count { it["status"] == "cleaning" }
    Page("Beds in use", big = if (got.data != null) "${all.count { it["status"] == "occupied" }}/${all.size}" else null, sub = "$dirt ${if (dirt == 1) "bed" else "beds"} being cleaned", side = if (got.data != null) "${all.count { it["status"] == "free" }}" to "free now" else null) { ShowList(got) { list ->
        Row(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(16.dp)) { listOf("In use" to C.brand, "Free" to C.mint, "Cleaning" to C.badTile).forEach { (name, c) -> Beside(6) { Box(Modifier.size(14.dp).background(c, CircleShape)); Small(name, w = 6) } } }
        val wards = list.map { it.s("ward") }.distinct(); val ward = @Composable { name: String -> Section(name) { Tiles(list.filter { it["ward"] == name }, 132.dp, 10) { b ->
            val s = b["status"]; val (fore, back) = when (s) { "free" -> C.brandDark to C.mint; "cleaning" -> C.bad to C.badTile; else -> Color.White to C.brand }
            Column(Modifier.heightIn(min = 92.dp).clip(CARD).background(back).padding(horizontal = 14.dp, vertical = 12.dp).semantics(true) {}, Arrangement.SpaceBetween) { Across { T(b.s("number"), Modifier.weight(1f), S.lead, 6, fore); Icon(if (s == "cleaning") "clean" else "bed", 20.dp, fore) }; Small(if (s == "occupied") b.s("patient") + (if (b.yes("leaving")) ", going home" else "") else if (s == "free") "Free" else "Cleaning", color = fore, w = 5) } } } }
        if (LocalRoom.current >= 1000.dp) Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { for (half in 0..1) Column(Modifier.weight(1f), Arrangement.spacedBy(20.dp)) { wards.filterIndexed { i, _ -> i % 2 == half }.forEach { ward(it) } } } else Stack(16) { wards.forEach { ward(it) } }
    } }
}
/** Free beds only. `first` puts some kinds of room at the top. */
@Composable
fun BedPick(value: String?, first: List<String> = emptyList(), change: (String) -> Unit) = ShowList(load("beds")) { all ->
    val free = all.filter { it["status"] == "free" }.sortedByDescending { it["category"] in first }.map { it.id to "${it["number"]}, ${ROOM_NAME[it["category"]]?.lowercase()}, ${rupees(it.n("rate"))}" }
    if (free.isEmpty()) Notice("No bed is free right now", Tone.Warn) else Pick("Bed", free, value, change)
}
