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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import com.sevacare.app.shared.ROOM_NAME
import kotlinx.coroutines.delay

/** What the insurer pays and what the family pays, as one bar with both numbers under it. */
@Composable
fun SplitBar(insurer: Long, you: Long) {
    val app = LocalApp.current
    Stack(8) {
        Row(Modifier.fillMaxWidth().height(18.dp), Arrangement.spacedBy(2.dp)) { if (insurer > 0) Box(Modifier.weight(insurer.toFloat()).fillMaxHeight().background(C.brand, RoundedCornerShape(topStart = 9.dp, bottomStart = 9.dp))); if (you > 0) Box(Modifier.weight(you.toFloat()).fillMaxHeight().background(C.coral, RoundedCornerShape(topEnd = 9.dp, bottomEnd = 9.dp))) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Column { Beside { Dot("insurance"); Muted(app.t("insurancePays")) }; T(rupees(insurer), w = 6) }; Column(horizontalAlignment = Alignment.End) { Beside { Dot("family"); Muted(app.t("youPay")) }; T(rupees(you), w = 6) } }
    }
}
/** Pays a share, an advance or the whole bill. The app never sees card details: the payment page belongs to the payment company. */
@Composable
fun Pay(x: Row, visitId: String, share: Row?, done: () -> Unit) {
    val app = LocalApp.current; val context = LocalContext.current; val d = doer(); val b = x.row("bill")!!; val locked = x.yes("locked"); val due = b.n("due")
    var amount by typing(typed(share?.n("amount") ?: if (locked) due else minOf(due, 10_000_00))); var method by typing("upi"); var pending by remember { mutableStateOf<Row?>(null) }; val paise = toPaise(amount) ?: 0
    fun finished(receipt: String?) { app.say("Paid ${rupees(paise)}. Receipt $receipt"); done() }
    val p = pending
    if (p?.get("url") != null) LaunchedEffect(p) { while (true) { delay(3000); val r = try { app.call("pay.status", obj("id" to p.id)).row() } catch (_: ApiError) { null }; if (r?.get("status") == "paid") { app.refresh(); finished(r["receipt"]); break } } }
    if (x["payMode"] == null) return Notice("Online payment is not switched on yet. Please pay at the billing desk", Tone.Warn)
    if (p != null) {
        if (p["mode"] == "test") { Notice("This is a practice payment. No money will move, because the hospital’s payment account is not connected yet", Tone.Warn); T(rupees(paise), size = S.head, w = 6); Send(d, "Complete practice payment") { d.run("pay.test", obj("id" to p.id)) { finished(it.row()?.get("receipt")) } } }
        else { T("Finish paying on the page that opened. This screen updates by itself once the bank confirms."); Btn("Open the payment page again", full = true) { p["url"]?.let { browse(context, it) } } }
        return
    }
    if (share != null) T(rupees(paise), size = S.head, w = 6) else Field("Amount", amount, { amount = it }, if (locked) "Left to pay: ${rupees(due)}. You can pay part of it" else "An advance is taken off the final bill. Anything extra is refunded", Keys.Decimal, prefix = "₹")
    Pick("Pay with", listOf("upi" to "UPI", "card" to "Card", "netbanking" to "Net banking"), method) { method = it }
    Send(d, if (paise > 0) "Pay ${rupees(paise)}" else "Enter an amount", paise > 0) { d.run("pay.start", some("visitId" to visitId, "amount" to paise, "method" to method, "shareId" to share?.id)) { pending = it.row(); it.row()?.get("url")?.let { u -> browse(context, u) } } }
}
/** Shares what is left between family members. The last one takes the odd rupees, so it always adds up. */
@Composable
fun Split(x: Row, visitId: String, done: () -> Unit) {
    val d = doer(); val patient = x.row("patient")!!; val got = load("family.list", obj("patientId" to patient.id)); val due = x.row("bill")!!.n("due"); var picked by remember { mutableStateOf<List<String>?>(null) }
    ShowList(got) { all -> val people = listOf("" to patient.s("name")) + all.filter { it.yes("can_pay") }.map { it.id to it.s("name") }; val chosen = picked ?: people.map { it.first }
        fun part(id: String): Long? { val i = chosen.indexOf(id); val each = due / maxOf(1, chosen.size) / 100 * 100; return if (i < 0) null else if (i == chosen.lastIndex) due - each * i else each }
        Stack {
            Muted("${rupees(due)} is shared equally between the people you choose. Each one sees and pays their own share.")
            people.forEach { (id, name) -> val mine = part(id); Card(if (mine != null) C.brand else C.hair, mine != null, press = { picked = if (id in chosen) chosen - id else chosen + id }, modifier = Modifier.semantics(true) { toggleableState = androidx.compose.ui.state.ToggleableState(mine != null) }) { Across { Box(Modifier.size(22.dp).background(if (mine != null) C.brand else Color.White, RoundedCornerShape(5.dp)).border(1.5.dp, C.brand, RoundedCornerShape(5.dp)), Alignment.Center) { if (mine != null) Icon("check", 16.dp, Color.White) }; T(name, Modifier.weight(1f), w = 5); T(mine?.let(::rupees) ?: "–") } } }
            if (all.any { !it.yes("can_pay") }) Small("To include someone else, turn on bills for them in Family.")
            Send(d, "Send shares", chosen.isNotEmpty()) { d.run("share.set", obj("visitId" to visitId, "shares" to chosen.map { mapOf("attenderId" to it.ifEmpty { null }, "amount" to part(it)) }), "Shares sent") { done() } }
        }
    }
}
/** What each kind of room would cost this family, with their own policy applied. */
@Composable
fun Rooms(visitId: String) {
    var days by typing("3"); val got = load("bill.rooms", obj("visitId" to visitId, "days" to days.toInt()))
    Pick("How many more days?", listOf("2" to "2 days", "3" to "3 days", "5" to "5 days"), days) { days = it }
    ShowList(got) { list -> Stack { list.forEach { r -> val now = r.yes("current"); Card(if (now) C.brand else C.hair, now) { Across { Grow { T(ROOM_NAME[r["category"]] ?: "", w = 6); Small("${rupees(r.n("rate"))} a day. " + if (now) "Your room now" else if (r.n("free") > 0) "${r["free"]} free" else "Full") }; Column(horizontalAlignment = Alignment.End) { Small("You pay"); T(rupees(r.n("you")), size = S.lead, w = 6) } }; SplitBar(r.n("insurer"), r.n("you")) } } } }
    Small("An estimate for room, nursing and doctor visits only. A room above your policy’s limit also lowers what the insurer pays for nursing, doctors and surgery. Ask the front desk to move rooms.")
}
