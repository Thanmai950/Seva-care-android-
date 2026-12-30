package com.sevacare.app.feature.board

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

/** Proposals for the board. The count stays hidden until you have voted, so nobody follows the crowd. */
@Composable
fun Votes() {
    val app = LocalApp.current; val got = load("motions.list"); val d = doer(); var open by remember { mutableStateOf(false) }
    Page("Board votes", deep = true, big = got.row?.rows("list")?.count { it["status"] == "open" }?.toString(), sub = "proposals open for voting", aside = { Btn("New proposal", icon = "plus") { d.error = null; open = true } }) { Show(got) { x -> val seats = x.rows("seats").size.coerceAtLeast(x.texts("seats").size); val list = x.rows("list")
        Muted("$seats ${if (seats == 1) "person has" else "people have"} a vote. You see the count after you vote. More than half must vote before the chairman can close it."); if (!open) Problem(d); if (list.isEmpty()) Empty("No proposals yet", "vote")
        list.forEach { m -> val s = m["status"]; val mine = m["mine"] != null; Card {
            Ends { Tag(if (s == "passed") "Passed" else if (s == "open") "Voting is open" else "Not passed", if (s == "passed") Tone.Good else if (s == "open") Tone.Warn else Tone.Plain); Small("${m["by"]}, ${dayTime(m.n("created_at"))}") }; Column { T(m.s("title"), size = S.lead, w = 6, heading = true); T(m.s("text")) }
            if (s == "open" && !mine) Wrap { listOf("yes" to "For", "no" to "Against", "abstain" to "No opinion").forEach { (k, name) -> Btn(name, if (k == "yes") Look.Main else Look.Plain, busy = d.busy == m.id + k, a11y = "$name: ${m["title"]}") { d.run("motion.vote", obj("id" to m.id, "choice" to k), "Vote recorded", m.id + k) } } }
            val r = m.row("result"); if (r != null) T("${r["yes"]} for, ${r["no"]} against, ${r["abstain"]} no opinion. ${m["voted"]} of $seats voted") else Muted("${m["voted"]} of $seats have voted")
            if (s == "open" && app.role == "chairman" && mine) Btn("Close voting", Look.Line, "lock", d.busy == m.id, a11y = "Close voting: ${m["title"]}") { d.run("motion.close", obj("id" to m.id), "Voting closed", m.id) }
        } }
    } }
    if (open) Sheet("New proposal", { open = false }) { var title by typing(); var text by typing(); Field("Title", title, { title = it }, "For example: Buy a second ultrasound machine", max = 120); Field("What the board should know", text, { text = it }, many = true); Send(d, "Send to the board", title.isNotBlank() && text.isNotBlank()) { d.run("motion.add", obj("title" to title, "text" to text), "Sent to the board") { open = false } } }
}
