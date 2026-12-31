package com.sevacare.app.feature.manage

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
import com.sevacare.app.feature.setup.PasteStaff
import com.sevacare.app.feature.work.HoursForm
import com.sevacare.app.shared.ROLE_NAME

/** Everyone who works here. Only the chairman can change who is on the board. */
@Composable
fun Staff(back: (() -> Unit)? = null) {
    val app = LocalApp.current; val chair = app.role == "chairman"; val got = load("staff.list"); val hasChair = "chairman" in (load("setup.get", if (chair) null else NOTHING).row?.texts("jobs") ?: emptyList()); var q by typing(); var who by remember { mutableStateOf<Row?>(null) }; var paste by remember { mutableStateOf(false) }; var hours by remember { mutableStateOf<Row?>(null) }
    Page(if (chair) "People" else "Staff", back, big = if (got.data != null) "${got.rows.count { it.yes("active") }}" else null, sub = "people work here", aside = { if (!chair) Btn("Paste a list", Look.Plain, "file") { paste = true }; Btn("Add staff", icon = "plus") { who = Row(NOTHING) } }) { ShowList(got) { all -> if (all.size > 8) Search(q, { q = it }, "Find a person", "Name, job or department")
        Rows(all.filter { matches(q, it["name"], ROLE_NAME[it["role"]], it["dept"], it["phone"]) }) { u -> val on = u.yes("active"); Item({ who = u }) { Face(u.s("name"), 44.dp); Grow { T(u.s("name"), w = 6, color = if (on) C.ink else C.ink2); Small(join(ROLE_NAME[u["role"]], u["dept"])) }; if (!on) Tag("Switched off"); Icon("right", 18.dp, C.ink2) } }
    } }
    who?.let { u -> Sheet(u["name"] ?: "Add staff", { who = null }) { Person(u, chair, hasChair, { who = null; hours = u }) { who = null } } }
    if (paste) Sheet("Paste a staff list", { paste = false }) { PasteStaff { paste = false } }
    hours?.let { h -> Sheet("Hours for ${h["name"]}", { hours = null }) { if (chair) T(hoursLine(h)) else HoursForm(h, h.id) { hours = null } } }
}
@Composable
private fun Person(u: Row, chair: Boolean, hasChair: Boolean, hours: () -> Unit, done: () -> Unit) {
    val d = doer(); val id = u["id"]; var name by typing(u.s("name")); var phone by typing(u.s("phone")); var title by typing(u.s("title")); var dept by typing(u.s("dept")); var fee by typing(typed(u.num("fee"))); var pay by typing(typed(u.num("pay"))); var job by remember { mutableStateOf(u["role"]) }; var signs by remember { mutableStateOf(u.texts("signs")) }; val leads = listOf("chairman", "board")
    Field("Name", name, { name = it }); Field("Mobile number", phone, { phone = it }, "They sign in with a code sent to this number", Keys.Phone, prefix = "+91"); Pick("Job", ROLE_NAME.toList().filter { chair || !hasChair || it.first !in leads }, job) { job = it }
    if (!chair && !hasChair && job == "chairman") Small("After this, only the chairman can change who is on the board."); Field("Qualification or title", title, { title = it }); Field("Department", dept, { dept = it })
    if (job == "doctor") { Checks("Signs reports (optional)", listOf("lab" to "Blood and urine", "scan" to "X-ray and scan"), signs) { signs = it }; Small("A report waits for this doctor before the patient sees it. Choose this for a pathologist or a radiologist.") }
    if (job == "doctor") Field("Consultation fee (optional)", fee, { fee = it }, "Leave empty to use the hospital’s usual fee", Keys.Decimal, prefix = "₹"); if (job != null && job !in leads) Field("Monthly salary (optional)", pay, { pay = it }, "Used on the Salaries page. Only administrators and the chairman see it", Keys.Decimal, prefix = "₹")
    Problem(d); Btn("Save", busy = d.busy == "staff.save" || d.busy == "pay.set", on = name.isNotBlank() && phone.isNotEmpty() && job != null, full = true) {
        val new = toPaise(pay); d.run("staff.save", some("id" to id, "name" to name, "phone" to phone, "title" to title, "dept" to dept, "role" to job, "signs" to signs.takeIf { job == "doctor" }).let { Row(it).with("fee" to toPaise(fee)).json }, "Saved") { if (new != u.num("pay")) d.run("pay.set", obj("userId" to it.row()!!.id, "pay" to new), "Saved") { done() } else done() }
    }
    if (id != null) Wrap { if (u["role"] == "doctor") Btn("Outpatient hours", Look.Plain, "clock", press = hours); if (u.yes("active")) Sure("Switch off this account", "Yes, sign them out", Look.Plain) { d.run("staff.active", obj("id" to id, "active" to false), "Switched off") { done() } } else Btn("Switch on again", Look.Plain) { d.run("staff.active", obj("id" to id, "active" to true), "Switched on") { done() } } }
}
