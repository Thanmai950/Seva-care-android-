package com.sevacare.app.feature.shell

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.sevacare.app.core.*
import com.sevacare.app.ui.*

private class Found(val key: String, val id: String?, val name: String, val note: String, val icon: String? = null)
/** The search on big screens: the person's own pages, and the patients they may already open. */
@Composable
fun Find() {
    val app = LocalApp.current; var q by typing(); val focus = LocalFocusManager.current; val role = app.role; val long = q.trim().length > 1
    val care = load("care.list", if (long && role in listOf("doctor", "nurse")) obj() else null); val bills = load("bills.list", if (long && role == "billing") obj() else null); val claims = load("claims.list", if (long && role == "insurance") obj() else null)
    val people = load("patients.search", if (q.trim().length > 2 && role == "reception") obj("q" to q.trim()) else null)
    val hint = if (role in listOf("doctor", "nurse", "billing", "insurance", "reception")) "Search a patient or a page" else "Search a page"
    fun at(v: Row) = join(v.row("bed")?.let { "Bed ${it["number"]}" } ?: v["token"]?.let { "Token $it" }, v.row("patient")?.get("uhid"))
    fun hit(v: Row) = matches(q, v.row("patient")?.get("name"), v.row("patient")?.get("uhid"), v.row("bed")?.get("number"))
    fun name(v: Row) = v.row("patient")?.s("name") ?: ""
    val list = if (!long) emptyList() else ((care.row?.let { it.rows("opd") + it.rows("ipd") } ?: emptyList()).filter(::hit).map { Found("patients", it.id, name(it), at(it)) } + bills.rows.filter(::hit).map { Found("bills", it.id, name(it), at(it)) } +
        (claims.row?.rows("claims") ?: emptyList()).filter { matches(q, it.row("visit")?.row("patient")?.get("name"), it["insurer"], it["policyNo"]) }.map { Found("claims", it.id, it.row("visit")?.let(::name) ?: "", it.s("insurer")) } + people.rows.map { Found("desk", it.s("uhid"), it.s("name"), join(it["uhid"], it["phone"])) } +
        tabsFor(app.hat, app.info) { app.t(it) }.filter { matches(q, it.label) }.map { Found(it.key, null, it.label, "Page", it.icon) }).take(6)
    fun done() { q = ""; focus.clearFocus() }
    Box(Modifier.widthIn(max = 440.dp)) {
        BasicTextField(q, { q = it.take(60) }, Modifier.fillMaxWidth().semantics { contentDescription = hint }, textStyle = LocalTextStyle.current.copy(color = C.ink), singleLine = true, interactionSource = remember { MutableInteractionSource() }, cursorBrush = SolidColor(C.brand)) { inner ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(C.floor, PILL).border(1.dp, C.line, PILL).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon("search", 20.dp, C.ink2); Box(Modifier.weight(1f)) { if (q.isEmpty()) T(hint, Modifier.clearAndSetSemantics {}, 14.sp, color = C.ink3, lines = 1); inner() } }
        }
        if (long) Popup(offset = IntOffset(0, with(LocalDensity.current) { 54.dp.roundToPx() }), onDismissRequest = ::done) { Column(Modifier.width(420.dp).heightIn(max = 380.dp).lift(CARD, true).clip(CARD).background(Color.White).verticalScroll(rememberScrollState()).padding(8.dp)) {
            if (list.isEmpty()) Muted("Nothing matches", Modifier.padding(16.dp))
            list.forEach { x -> Item({ done(); app.go(x.key, x.id) }) { if (x.icon != null) Tile(x.icon) else Face(x.name); Grow { T(x.name, w = 6); Small(x.note) } } } } }
    }
}
