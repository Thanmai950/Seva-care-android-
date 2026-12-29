package com.sevacare.app.feature.desk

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

/** Every bed in the hospital, ward by ward, as it is right now. */
@Composable
fun Beds() {
    val got = load("beds"); val all = got.rows
    Page("Beds", aside = if (all.isEmpty()) null else ({ Muted("${all.count { it["status"] == "free" }} of ${all.size} free") })) { ShowList(got) { list ->
        Stack(24) { list.map { it.s("ward") }.distinct().forEach { ward -> Section(ward) { Tiles(list.filter { it["ward"] == ward }, 140.dp) { b ->
            val s = b["status"]; val (fore, back) = when (s) { "free" -> C.good to Color.White; "cleaning" -> C.warn to C.warnSoft; else -> C.ink2 to Color.White }
            Column(Modifier.heightIn(min = 104.dp).clip(CARD).background(if (s == "free") C.goodSoft else if (s == "cleaning") back else C.floor).padding(12.dp).semantics(true) {}, Arrangement.SpaceBetween) { Across { Lead(b.s("number"), Modifier.weight(1f)); if (s == "occupied") Face(b.s("patient"), 36.dp) else Icon(if (s == "free") "check" else "clean", 20.dp, fore) }; Small(if (s == "occupied") b.s("patient") + (if (b.yes("leaving")) ", going home" else "") else if (s == "free") "Free" else "Cleaning", color = fore, w = 5) }
        } } } }
    } }
}
/** Free beds only. `first` puts some kinds of room at the top. */
@Composable
fun BedPick(value: String?, first: List<String> = emptyList(), change: (String) -> Unit) = ShowList(load("beds")) { all ->
    val free = all.filter { it["status"] == "free" }.sortedByDescending { it["category"] in first }.map { it.id to "${it["number"]}, ${ROOM_NAME[it["category"]]?.lowercase()}, ${rupees(it.n("rate"))}" }
    if (free.isEmpty()) Notice("No bed is free right now", Tone.Warn) else Pick("Bed", free, value, change)
}
