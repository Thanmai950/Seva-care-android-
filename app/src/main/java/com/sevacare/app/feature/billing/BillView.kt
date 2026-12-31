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
import com.sevacare.app.feature.insurance.MyInsurance
import com.sevacare.app.feature.insurance.Papers
import com.sevacare.app.shared.ROOM_NAME

/** The family's bill: the visit happening now, or an earlier one. */
@Composable
fun MyBill() {
    val app = LocalApp.current; val home = load("home", app.ofPatient); val h = app.hat; val care = load("care", if (h != null && (h.type == "patient" || h.canMedical)) app.ofPatient else null); var old by remember { mutableStateOf<String?>(null) }
    Show(home) { x ->
        val ended = care.row?.rows("visits") ?: emptyList(); val cover = x.row("access")?.yes("pay") == true && app.has("insurance"); val id = old ?: x.row("visit")?.id
        if (id != null) key(id) { BillView(id, if (old != null) ({ old = null }) else null, if (old != null) emptyList() else ended, old == null && cover) { old = it } }
        else Page(app.t("bill"), kick = app.hat?.name) { if (ended.isNotEmpty()) PastBills(ended) { old = it } else Empty("Bills will appear here once you check in", "bill"); if (cover) MyInsurance(app.pid) }
    }
}
@Composable private fun PastBills(list: List<Row>, open: (String) -> Unit) = Section("Earlier visits") { Rows(list) { v -> Go(dateLabel(v.s("date")), listOfNotNull(v.row("doctor")?.get("name"), v["reason"]).joinToString(". ")) { open(v.id) } } }

/** One bill, the same for the family and the billing desk: every line, who pays it, and why. `desk` says whether closing it is the next step. */
@Composable
fun BillView(visitId: String, back: (() -> Unit)? = null, past: List<Row> = emptyList(), cover: Boolean = false, desk: Boolean? = null, pick: (String) -> Unit = {}) {
    val app = LocalApp.current; val context = androidx.compose.ui.platform.LocalContext.current; val got = load("bill", obj("visitId" to visitId)); var open by remember { mutableStateOf<String?>(null) }; var share by remember { mutableStateOf<Row?>(null) }
    val x = got.row ?: return Page(app.t("bill"), back) { Loading(got.error) }
    val b = x.row("bill")!!; val due = b.n("due"); val locked = x.yes("locked"); val policy = x.row("policy"); val patient = x.row("patient")!!; val ipd = x["kind"] == "ipd"
    val mine = x.rows("shares").find { it["status"] == "open" && it["phone"] == app.me?.get("phone") }; val canPay = x.row("access")!!.yes("pay") && due > 0 && !x.yes("ended")
    val status = when (b["insurerStatus"]) { "estimate" -> app.t("estimate") to Tone.Warn; "confirmed" -> app.t("confirmed") to Tone.Good; "rejected" -> app.t("rejectedByInsurer") to Tone.Bad; else -> null }
    fun pay(s: Row?) { share = s; open = "pay" }
    val head = if (!x.row("access")!!.yes("family")) patient.s("name") else if (due < 0) "The hospital owes you" else app.t(if (mine != null) "yourShare" else "toPay")
    Page(head, back, deep = true, big = rupees(mine?.n("amount") ?: kotlin.math.abs(due)), sub = if (policy != null) app.t("coversLine", "x" to rupees(b.n("total")), "y" to rupees(b.n("insurer"))) else "${app.t("total")} ${rupees(b.n("total"))}", hero = if (canPay && desk == null) ({ Btn(if (mine != null) app.t("payNow", "x" to rupees(mine.n("amount"))) else if (locked) app.t("payNow", "x" to rupees(due)) else "Pay an advance", full = true) { pay(mine) } }) else null, aside = if (b.rows("lines").isNotEmpty()) ({ PaperButton(visitId, "bill", app.t("printBill")) }) else null) { Columns({
        Card {
            Ends { Column { Muted(app.t("total")); T(rupees(b.n("total")), size = S.head, w = 6) }; status?.let { Tag(it.first, it.second) } }
            if (policy != null) SplitBar(b.n("insurer"), b.n("you"))
            Stack(4) { Amount(app.t("paidSoFar"), rupees(b.n("paid"))); Across { T(if (due < 0) "The hospital owes you" else app.t("toPay"), Modifier.weight(1f), S.lead, 6); T(rupees(kotlin.math.abs(due)), size = S.title, w = 6) } }
            mine?.let { m -> Notice(Tone.Warn, "family") { T("Your share is ${rupees(m.n("amount"))}") } }
            Wrap(12) { if (canPay) { if (mine != null) Btn("Pay all ${rupees(due)}", Look.Plain) { pay(null) }; Btn(app.t("split"), Look.Line, "family") { open = "split" } }; if (ipd && !locked) Btn(app.t("compareRooms"), Look.Plain, "bed") { open = "rooms" } }
            if (ipd && !locked) Small("The final bill opens after the doctor says it is time to go home. Until then you can pay an advance.")
        }
        val claim = x.row("claim")
        if (claim?.get("stage") == "final_sent") Notice(app.t("waitFree"), Tone.Plain, "clock")
        if (claim?.get("stage") == "rejected" && desk == null) Section(app.t("noHead")) { claim.rows("log").lastOrNull { it["event"] == "rejected" }?.get("note")?.let { T(it, w = 6) }; T(app.t("noPay")); T(app.t("noWrite")); T(app.t("noCall")); Btn("155255", Look.Plain, "phone") { dial(context, "155255") } }
        if (desk != null) BillDesk(x, visitId, desk)
        x.rows("shares").takeIf { it.isNotEmpty() }?.let { Section("Family shares") { it.forEach { s -> Across { T(s.s("name"), Modifier.weight(1f)); T(rupees(s.n("amount"))); if (s["status"] == "paid") Tag("Paid", Tone.Good) else Tag("Waiting") } } } }
        x.rows("payments").takeIf { it.isNotEmpty() }?.let { Section("Receipts") { it.forEach { p -> Across { Grow { T(p.s("payer"), w = 5); Small("${dayTime(p.n("at"))}, ${p.s("method").uppercase()}, receipt ${p["receipt"]}") }; T(rupees(p.n("amount"))) } } } }
        if (past.isNotEmpty()) PastBills(past, pick); if (cover) MyInsurance(patient.id)
    }, {
        Section(app.t("allCharges")) {
            Rows(b.rows("lines")) { l -> val q = l.n("qty"); Stack(4, Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { Across(top = true) { T(if (l["category"] == "room") "${ROOM_NAME[l["label"]] ?: l["label"]}, $q ${if (q > 1) "days" else "day"}" else l.s("label") + if (q > 1) " × $q" else "", Modifier.weight(1f), w = 5); T(rupees(l.n("amount")), w = 5) }
                if ((policy != null || l["why"] == "discount") && l.n("you") != 0L) Across(top = true) { Small(if (l["why"] in listOf("covered", "no_policy")) "" else app.t("w_${l["why"]}"), Modifier.weight(1f)); Small("${app.t("youPay")} ${rupees(l.n("you"))}", color = C.warn, w = 5) } } }
            if (b.n("copay") > 0) Amount(app.t("copay", "x" to policy?.get("copay")), rupees(b.n("copay"))); if (b.n("overLimit") > 0) Amount("Above the cover left in the policy", rupees(b.n("overLimit"))); if (b.n("cut") > 0) Amount("Cut by the insurer in the final approval", rupees(b.n("cut")))
        }
        policy?.let { p -> Section("Insurance") { Muted("${p["insurer"]}${p["tpa"]?.let { ", through $it" } ?: ""}. Policy ${p["number"]}. " + if (p.n("roomCap") > 0) "Room rent is covered up to ${rupees(p.n("roomCap"))} a day." else "No limit on room rent."); x.row("claim")?.let { ClaimLog(it.rows("log")) }; if (!cover) Papers(patient.id) } }
    }) }
    when (open) {
        "pay" -> Sheet(if (share != null) "Pay your share" else if (locked) app.t("pay") else "Pay an advance", { open = null }) { Pay(x, visitId, share) { open = null } }
        "split" -> Sheet(app.t("split"), { open = null }) { Split(x, visitId) { open = null } }
        "rooms" -> Sheet(app.t("compareRooms"), { open = null }) { Rooms(visitId) }
    }
}
private val EVENTS = mapOf("opened" to "Claim opened", "pre_sent" to "First approval asked for", "pre_ok" to "First approval received", "query" to "Insurer asked a question", "reply" to "Hospital replied", "bill_closed" to "Final bill ready", "final_sent" to "Final approval asked for", "final_ok" to "Final approval received", "rejected" to "Not approved", "settled" to "Insurer paid the hospital", "asked_family" to "Family asked", "family_replied" to "Family replied", "more_sent" to "More asked for", "more_refused" to "More was not approved", "reminded" to "Reminder about the money", "short_paid" to "Insurer paid the rest", "short_left" to "Missing amount given up")
/** Everything that has happened to a claim, the newest first. */
@Composable fun ClaimLog(log: List<Row>) = Stack(8) { log.reversed().forEachIndexed { i, e -> Across(top = true) { Grow { T(join(EVENTS[e["event"]], e.num("amount")?.takeIf { it > 0 }?.let(::rupees)), w = if (i == 0) 6 else 4); e["note"]?.let { Small(it) } }; Small(dayTime(e.n("at"))) } } }
