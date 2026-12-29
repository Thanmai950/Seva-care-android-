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

fun policyLine(p: Row) = "${rupees(p.n("sum_left"))} cover left" + (if (p.n("room_cap") > 0) ", room up to ${rupees(p.n("room_cap"))} a day" else ", no room limit") + if (p.n("copay_pct") > 0) ", ${p["copay_pct"]}% co-pay" else ""

/** One form for a policy, used by patients at home and by the front desk. */
@Composable
fun PolicyForm(d: Doer, label: String, first: Row? = null, save: (Map<String, Any?>) -> Unit) {
    val got = load("insurers.list")
    var company by remember { mutableStateOf(first?.let { it["insurer_id"] ?: "other" }) }; var insurer by typing(first?.s("insurer") ?: ""); var tpa by typing(first?.s("tpa") ?: ""); var number by typing(first?.s("policy_no") ?: ""); var sum by typing(typed(first?.num("sum_left"))); var cap by typing(typed(first?.num("room_cap")?.takeIf { it > 0 }))
    var copay by typing(first?.get("copay_pct") ?: "0"); var valid by typing(first?.s("valid_to") ?: ""); var prop by remember { mutableStateOf(first?.let { it["proportionate"] == null || it.yes("proportionate") } ?: true) }
    ShowList(got) { all ->
        val other = company == "other" || all.isEmpty(); val known = if (other) null else all.find { it.id == company }
        Stack {
            if (all.isNotEmpty()) Pick("Insurance company", all.map { it.id to it.s("name") } + ("other" to "Another company"), company) { company = it }
            if (other) { Field(if (all.isNotEmpty()) "Name of the company" else "Insurance company", insurer, { insurer = it }); Field("Claims company (TPA), if any", tpa, { tpa = it }, "Printed on the insurance card") }
            Field("Policy number", number, { number = it }); Field("Cover left", sum, { sum = it }, "The sum insured, less any claims already made this year", Keys.Number, prefix = "₹")
            Field("Room rent limit a day", cap, { cap = it }, "Leave empty if the policy has no limit", Keys.Number, prefix = "₹"); Field("Co-pay %", copay, { copay = it }, "The part of each claim you pay yourself. Often 0", Keys.Number, max = 3); DateField("Valid until (optional)", valid, { valid = it })
            Toggle("Other charges are reduced too", prop, "If the room is above the limit, the policy also pays less for nursing, doctors and surgery. Most policies do this") { prop = it }
            Send(d, label, (if (other) insurer.isNotBlank() else known != null) && number.isNotBlank() && (toPaise(sum) ?: 0) > 0) {
                save(buildMap { first?.get("id")?.let { put("id", it) }; put("insurerId", known?.id); put("insurer", known?.s("name") ?: insurer); put("tpa", known?.s("tpa") ?: tpa); put("number", number); put("sumLeft", toPaise(sum)); put("roomCap", toPaise(cap)); put("proportionate", prop); put("copay", copay.toIntOrNull() ?: 0); put("validTo", valid.ifEmpty { null }) })
            }
        }
    }
}
