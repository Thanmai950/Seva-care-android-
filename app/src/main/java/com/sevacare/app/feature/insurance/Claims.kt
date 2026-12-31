package com.sevacare.app.feature.insurance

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

private val STAGE = mapOf("to_send" to ("Send first request" to "todo"), "final_to_send" to ("Send final bill" to "todo"), "pre_sent" to ("First approval" to "insurer"), "final_sent" to ("Final approval" to "insurer"), "pre_ok" to ("First approval in" to "done"), "final_ok" to ("Waiting for money" to "done"), "rejected" to ("Not approved" to "done"), "settled" to ("Settled" to "done"))

private val AGES = listOf("Up to 15 days", "16 to 30 days", "31 to 60 days", "Over 60 days")

/** Every cashless claim, by who has to move next. The one closest to its time limit is on top. */
@Composable
fun Claims(id: String?) {
    val app = LocalApp.current; val got = load("claims.list"); var q by typing(); val x = got.row; val all = x?.rows("claims") ?: emptyList()
    val open = all.find { it.id == id }; if (open != null) return Claim(open, x!!.s("hospital"))
    fun side(c: Row) = if (c["query"] != null) "todo" else STAGE[c["stage"]]?.second
    val asks = all.count { it["query"] != null }
    fun count(key: String) = all.count { side(it) == key }
    Page("Claims", sub = app.info?.s("hospital"), alert = if (asks > 0) "$asks ${if (asks == 1) "question" else "questions"} to answer" else null) { Show(got) {
        Stats(Stat("Pending claims", short(all.filter { side(it) != "done" }.sumOf { it.num("final_asked") ?: it.num("asked") ?: it.n("expected") }), "shield", lit = true), Stat("For us to send", "${count("todo")}", "ahead", if (count("todo") > 0) "Papers and questions" else "Nothing to send", if (count("todo") > 0) Tone.Bad else Tone.Good), Stat("With the insurer", "${count("insurer")}", "clock"), Stat("Answered", "${count("done")}", "check"))
        val money = x!!.rows("money"); if (money.isNotEmpty()) Section("Money to collect") { Rows(money) { m -> Stack(8, Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Across { Grow { T(m.s("insurer"), w = 6); Small("${plural(m.n("claims"), "claim")}. Oldest approval ${if (m.n("days") > 0) "${plural(m.n("days"), "day")} ago" else "today"}") }; T(rupees(m.n("amount")), w = 6) }
            Wrap { m.texts("ages").map { it.toDouble().toLong() }.forEachIndexed { i, a -> if (a > 0) Tag("${AGES[i]}: ${rupees(a)}", if (i > 1) Tone.Bad else if (i == 1) Tone.Warn else Tone.Plain) } } } } }
        if (all.size > 6) Search(q, { q = it }, "Find a claim", "Name, insurer or policy number")
        val groups = listOf("todo" to "For us to send", "insurer" to "With the insurer", "done" to "Answered").map { (key, name) -> Triple(key, name, all.filter { (if (it["query"] != null) "todo" else STAGE[it["stage"]]?.second) == key && matches(q, it.row("visit")?.row("patient")?.get("name"), it["insurer"], it["policyNo"]) }.sortedBy { it.num("clock_at") ?: Long.MAX_VALUE }) }
        @Composable fun column(g: Triple<String, String, List<Row>>) = Section("${g.second}, ${g.third.size}") { if (g.third.isEmpty()) Muted("Nothing here"); g.third.forEach { c -> ClaimCard(c, g.first) { app.go("claims", c.id) } } }
        if (roomy) Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { groups.forEach { Box(Modifier.weight(1f)) { column(it) } } } else groups.forEach { column(it) }
    } }
}
@Composable
private fun ClaimCard(c: Row, group: String, open: () -> Unit) = Card(press = open) {
    Across { Face(c.row("visit")?.row("patient")?.s("name") ?: "", 44.dp); T(c.row("visit")?.row("patient")?.s("name") ?: "", Modifier.weight(1f), w = 6) }; Small(c.s("insurer")); c.num("clock_at")?.let { Wait(it, c.num("clock_min")) }
    Ends { Wrap { if (c["query"] != null) Tag("Reply to a question", Tone.Warn, "alert") else Tag(if (c["short_state"] == "open") "Paid less" else STAGE[c["stage"]]?.first ?: "", if (c["stage"] == "rejected") Tone.Bad else if (group == "done") Tone.Good else Tone.Plain); val missing = c.texts("missing").size; if (c["ask"] != null) Tag("Family asked", icon = "family") else if (group == "todo" && missing > 0) Tag("$missing missing", Tone.Warn, "file") }
        T(rupees(listOf("final_ok", "final_asked", "pre_ok", "asked", "expected").firstNotNullOfOrNull { c.num(it) } ?: 0), w = 6) }
}
