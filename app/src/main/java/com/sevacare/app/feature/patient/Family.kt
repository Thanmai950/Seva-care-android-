package com.sevacare.app.feature.patient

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

/** Who may follow this visit, and what each of them may see. */
@Composable
fun Family() {
    val app = LocalApp.current; val got = load("family.list", app.ofPatient); val manage = app.hat?.type == "patient"; var edit by remember { mutableStateOf<Row?>(null) }
    val d = doer(); val add: (@Composable FlowRowScope.() -> Unit)? = if (manage) ({ Btn("Add someone", icon = "plus") { edit = Row(NOTHING) } }) else null
    fun allow(a: Row, medical: Boolean, pay: Boolean) = d.run("family.save", obj("patientId" to app.pid, "id" to a.id, "name" to a["name"], "phone" to a["phone"], "relation" to a["relation"], "canMedical" to medical, "canPay" to pay), "Saved", a.id)
    Page(app.t("family"), sub = app.t("familySub"), aside = add) { ShowList(got) { list ->
        list.find { it.yes("mine") }?.let { m -> Ticket { Across { T("Attender pass", Modifier.weight(1f), S.lead, 6); Face(m.s("name"), 44.dp) }; T("${m["name"]}, ${m.s("relation").lowercase()} of ${app.hat?.name}", color = C.onBrand); CutLine(); T(m.s("pass_code").toList().joinToString(" "), size = S.head, w = 8); Small("Show this code to the guard or the nurse to enter the ward") } }
        Tiles(list.filter { !it.yes("mine") }, 320.dp, 16) { a -> val h = a.yes("can_medical"); val b = a.yes("can_pay"); val first = a.s("name").substringBefore(' ')
            Card { Across { Face(a.s("name"), 52.dp); Grow { Lead(a.s("name")); Muted(join(a["relation"], a["phone"])) }; if (manage) Btn("Change", Look.Plain, a11y = "Change ${a["name"]}") { edit = a } }
                if (manage) { Hair(); Toggle("See health records, $first", h) { allow(a, it, b) }; Toggle("See and pay bills, $first", b) { allow(a, h, it) } }
                else Wrap(6) { Tag(if (h) "Sees health" else "No health records", if (h) Tone.Good else Tone.Plain, if (h) "check" else "lock"); Tag(if (b) "Sees and pays bills" else "No bills", if (b) Tone.Good else Tone.Plain, if (b) "check" else "lock") } } }
        Problem(d)
        if (manage && list.isEmpty()) Empty("No one has been added yet", "family")
        if (manage) Ticket(press = { app.go("care", "life") }) { Across { Tile("lock"); Grow { Lead(app.t("shareRecord")); Small("A code for another doctor or hospital. You choose how long it works.") }; Icon("right", 20.dp) } }
    } }
    edit?.let { Sheet(if (it["id"] != null) "Change access" else "Add someone", { edit = null }) { EditAttender(it) { edit = null } } }
}
@Composable
private fun EditAttender(a: Row, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var name by typing(a.s("name")); var phone by typing(a.s("phone")); var relation by typing(a.s("relation")); var medical by remember { mutableStateOf(a.yes("can_medical")) }; var pay by remember { mutableStateOf(a.yes("can_pay")) }
    Field("Name", name, { name = it }); Field("Mobile number", phone, { phone = it }, "They sign in with this number", Keys.Phone, prefix = "+91"); Field("Relation", relation, { relation = it }, "For example daughter, brother or friend")
    Toggle("Health records", medical, "Medicines, reports and doctor’s notes") { medical = it }; Toggle("Bills", pay, "See the bill, insurance and pay") { pay = it }
    Problem(d); Btn("Save", busy = d.busy == "family.save", full = true) { d.run("family.save", some("patientId" to app.pid, "id" to a["id"], "name" to name, "phone" to phone, "relation" to relation, "canMedical" to medical, "canPay" to pay), "Saved") { done() } }
    if (a["id"] != null) Sure("Remove access", "Yes, remove ${a["name"]}", Look.Danger, full = true, busy = d.busy == "family.remove") { d.run("family.remove", obj("patientId" to app.pid, "id" to a.id), "Access removed") { done() } }
}
