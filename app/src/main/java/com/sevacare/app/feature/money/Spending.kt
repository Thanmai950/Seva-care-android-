package com.sevacare.app.feature.money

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
import com.sevacare.app.feature.board.MONEY_NAMES

/** What the hospital spends. Large amounts go to the chairman first. */
@Composable
fun Spending() {
    val app = LocalApp.current; val got = load("expenses.list"); var open by remember { mutableStateOf(false) }
    val all = got.row?.rows("list"); val held = all?.count { it["status"] == "waiting" } ?: 0
    Page("Spending", deep = true, big = all?.let { short(it.filter { e -> e["status"] == "recorded" && e.s("day").take(7) == today().take(7) }.sumOf { e -> e.n("amount") }) }, sub = "recorded this month", alert = if (held > 0) "$held waiting for approval" else null, aside = if (app.role == "admin") ({ Btn("Add spending", icon = "plus") { open = true } }) else null) { Show(got) { x -> val list = x.rows("list"); if (list.isEmpty()) Empty("Record salaries, rent, purchases and repairs here, so reports show what is left", "price")
        Rows(list) { e -> Item { Grow(4) { T(e.s("payee"), w = 5); Small("${MONEY_NAMES[e["category"]]}, ${dateLabel(e.s("day"))}"); if (e["status"] == "waiting") Tag("Waiting for approval", Tone.Warn) else if (e["status"] != "recorded") Tag("Declined") }; T(rupees(e.n("amount")), w = 6) } }
    } }
    if (open) Sheet("Add spending", { open = false }) { val d = doer(); var cat by remember { mutableStateOf<String?>(null) }; var payee by typing(); var amount by typing(); var day by typing(today())
        Pick("What for", listOf("salaries", "medicines", "equipment", "supplies", "rent", "power_water", "repairs", "food", "other").map { it to MONEY_NAMES.getValue(it) }, cat) { cat = it }; Field("Paid to", payee, { payee = it }); Field("Amount", amount, { amount = it }, got.row?.num("limit")?.let { "Above ${rupees(it)}, this goes to the chairman first" }, Keys.Decimal, prefix = "₹"); DateField("Date", day, { day = it }, max = today())
        Send(d, "Save", cat != null && payee.isNotBlank() && (toPaise(amount) ?: 0) > 0) { d.run("expense.add", obj("category" to cat, "payee" to payee, "amount" to toPaise(amount), "day" to day), "Saved") { open = false } } }
}
