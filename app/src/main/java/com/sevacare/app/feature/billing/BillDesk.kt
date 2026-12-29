package com.sevacare.app.feature.billing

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

/** What the people at the desk can do with a bill. */
@Composable
fun BillDesk(x: Row, visitId: String, ready: Boolean) {
    val app = LocalApp.current; val d = doer(); val b = x.row("bill")!!; val due = b.n("due"); val ended = x.yes("ended"); val locked = x.yes("locked"); val billing = app.role == "billing"
    var open by remember { mutableStateOf<String?>(null) }; var amount by typing(); var payer by typing(); var why by typing(); var method by typing("cash"); var line by remember { mutableStateOf<String?>(null) }; val paise = toPaise(amount) ?: 0
    fun start(o: String) { amount = if (o == "take") typed(due.coerceAtLeast(0)) else ""; payer = x.row("patient")!!.s("name"); why = ""; line = null; d.error = null; open = o }
    val done: (kotlinx.serialization.json.JsonElement) -> Unit = { open = null }; val close = { open = null }
    if (!ended || due < 0) Card { T("At the desk", size = S.lead, w = 6, heading = true)
        Wrap {
            if (ready && billing) Sure("Close final bill", "Yes, close at ${rupees(b.n("total"))}", Look.Line, "lock", busy = d.busy == "bill.close") { d.run("bill.close", obj("visitId" to visitId), "Final bill closed") }
            if ((due > 0 || !locked) && !ended) Btn("Take payment") { start("take") }
            if (locked && due < 0 && billing) Sure("Refund ${rupees(-due)}", "Yes, the money is returned", Look.Line, busy = d.busy == "pay.refund") { d.run("pay.refund", obj("visitId" to visitId, "method" to "upi"), "Refund recorded") }
            if (billing && !locked) { if (due > 0) Btn("Ask for a discount", Look.Plain) { start("discount") }; Btn("Add charge", Look.Plain, "plus") { start("add") }; Btn("Remove charge", Look.Plain) { start("void") } }
        }
        if (ready) Small("Closing stops new charges and sends the bill to the insurance desk or the family."); if (open == null) Problem(d)
    }
    when (open) {
        "add" -> Sheet("Add charge", close) { AddCharge(visitId, close) }
        "take" -> Sheet("Take payment", close) { Field("Amount", amount, { amount = it }, keys = Keys.Decimal, prefix = "₹"); Field("Paid by", payer, { payer = it }); Pick("How", listOf("cash" to "Cash", "upi" to "UPI", "card" to "Card", "cheque" to "Cheque"), method) { method = it }; Send(d, "Payment received", paise > 0 && payer.isNotBlank()) { d.run("pay.desk", obj("visitId" to visitId, "amount" to paise, "method" to method, "payer" to payer), "Payment recorded", then = done) } }
        "discount" -> Sheet("Ask for a discount", close) { Field("Amount", amount, { amount = it }, "Left to pay: ${rupees(due)}", Keys.Decimal, prefix = "₹"); Field("Reason", why, { why = it }, "An administrator or the chairman reads this and decides"); Send(d, "Send for approval", paise > 0 && why.isNotBlank()) { d.run("discount.ask", obj("visitId" to visitId, "amount" to paise, "reason" to why), "Sent for approval", then = done) } }
        "void" -> Sheet("Remove charge", close) { Pick("Charge", b.rows("lines").filter { it["category"] != "room" && it.n("amount") > 0 }.map { it.id to "${it["label"]}, ${rupees(it.n("amount"))}" }, line) { line = it }; Field("Reason", why, { why = it }, "This is kept in the activity log"); Send(d, "Remove", line != null && why.isNotBlank(), Look.Danger) { d.run("charge.void", obj("id" to line, "reason" to why), "Charge removed", then = done) } }
    }
}
/** Adds care that was given to the bill. Medicines, tests and blood add themselves. */
@Composable
fun AddCharge(visitId: String, done: () -> Unit) {
    val got = load("catalog"); val d = doer(); var code by remember { mutableStateOf<String?>(null) }; var qty by typing("1")
    ShowList(got) { all -> Pick("What was given", all.filter { it["category"] !in listOf("medicine", "lab", "scan") && !it.id.startsWith("blood_") }.map { it.id to it.s("label") }, code) { code = it } }
    Field("How many", qty, { qty = it }, keys = Keys.Number, max = 4); Send(d, "Add to bill", code != null && (qty.toIntOrNull() ?: 0) > 0) { d.run("charge.add", obj("visitId" to visitId, "code" to code, "qty" to qty.toInt()), "Added to the bill") { done() } }
}
