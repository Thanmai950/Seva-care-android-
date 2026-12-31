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

/** The companies this hospital takes cashless patients from, and the papers each one wants. */
@Composable
fun Insurers(back: (() -> Unit)? = null) {
    val got = load("insurers.list"); var edit by remember { mutableStateOf<Row?>(null) }
    Page("Insurers", back, big = if (got.data != null) "${got.rows.size}" else null, sub = "companies you take cashless patients from", aside = { Btn("Add insurer", icon = "plus") { edit = Row(NOTHING) } }) {
        Muted("The front desk picks from this list, and each claim shows which papers are missing.")
        ShowList(got) { list -> if (list.isEmpty()) Empty("No insurers yet", "shield") else Rows(list) { x -> Go(x.s("name"), (if (x["connected"] != null) "Connected, sample. " else "") + (x["tpa"]?.let { "Through $it. " } ?: "") + "Needs ${paperList(x.texts("papers")).ifEmpty { "no papers" }}", before = { Tile("shield") }) { edit = x } } }
    }
    edit?.let { x -> Sheet(if (x["id"] != null) "Insurer" else "Add insurer", { edit = null }) { InsurerForm(x) { edit = null } } }
}
@Composable
private fun InsurerForm(x: Row, done: () -> Unit) {
    val d = doer(); var name by typing(x.s("name")); var tpa by typing(x.s("tpa")); var portal by typing(x.s("portal")); var phone by typing(x.s("phone")); var papers by remember { mutableStateOf(if (x["id"] != null) x.texts("papers") else listOf("insurance_card", "id_proof")) }
    fun save(active: Boolean) = d.run("insurers.save", some("id" to x["id"], "name" to name, "tpa" to tpa, "portal" to portal, "phone" to phone, "papers" to papers, "active" to active), if (active) "Saved" else "Removed") { done() }
    Field("Company name", name, { name = it }); Field("Claims company (TPA), if any", tpa, { tpa = it }); Field("Portal address (optional)", portal, { portal = it }, "Where you send cashless requests. Starts with https://", Keys.Address); Field("Helpline (optional)", phone, { phone = it }, keys = Keys.Phone)
    Checks("Papers", PAPER_OPTIONS, papers) { papers = it }; Send(d, "Save", name.isNotBlank()) { save(true) }
    if (x["id"] != null) Sure("Remove from list", "Yes, remove this company", Look.Danger, full = true) { save(false) }
}
