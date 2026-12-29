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
    Page(app.t("family"), narrow = true, aside = if (manage) ({ Btn("Add someone", icon = "plus") { edit = Row(NOTHING) } }) else null) { ShowList(got) { list ->
        list.find { it.yes("mine") }?.let { m -> Panel(C.sun) { Across { Face(m.s("name"), 52.dp); Lead("Attender pass") }; T("${m["name"]}, ${m.s("relation").lowercase()} of ${app.hat?.name}"); T(m.s("pass_code").toList().joinToString(" "), size = S.head, w = 6); Small("Show this code to the guard or the nurse to enter the ward", color = C.ink) } }
        if (manage) Muted("People you add can follow the visit from their own phone. You decide who sees health records and who sees bills, and you can change it at any time.")
        list.filter { !it.yes("mine") }.forEach { a -> Card { Across { Face(a.s("name"), 50.dp); Grow { T(a.s("name"), w = 6); Muted(join(a["relation"], a["phone"])) }; if (manage) Btn("Change", Look.Plain, a11y = "Change ${a["name"]}") { edit = a } }
            val h = a.yes("can_medical"); val b = a.yes("can_pay"); Wrap { Tag(if (h) "Sees health" else "No health records", if (h) Tone.Good else Tone.Plain, if (h) "check" else "lock"); Tag(if (b) "Sees and pays bills" else "No bills", if (b) Tone.Good else Tone.Plain, if (b) "check" else "lock") } } }
        if (manage && list.isEmpty()) Empty("No one has been added yet", "family")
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
