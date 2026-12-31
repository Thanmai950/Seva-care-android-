package com.sevacare.app.feature.setup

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
import androidx.compose.foundation.shape.CircleShape
import com.sevacare.app.feature.insurance.Insurers
import com.sevacare.app.feature.manage.Prices
import com.sevacare.app.feature.manage.Staff

private class Stop(val key: String, val name: String, val note: String, val done: Boolean)
private fun stops(d: Row): List<Stop> {
    val n = d.row("counts")!!; val parts = d.texts("parts"); val saved = d.yes("saved"); val beds = n.n("beds"); val services = n.n("services"); val medicines = n.n("medicines"); val doctors = n.n("doctors"); val insurers = d.n("insurers"); val depts = d.texts("departments").size
    return listOfNotNull(
        Stop("details", "Hospital details", if (saved) "${d["name"]}. ${if (depts > 0) plural(depts, "department") else "No departments yet"}" else "Name, size, departments and what you offer", saved),
        Stop("beds", "Wards and beds", if (beds > 0) "${plural(beds, "bed")} in ${plural(d.rows("wards").size, "ward")}" else "Add your wards, room types and daily rates", beds > 0).takeIf { "wards" in parts },
        Stop("prices", "Services and prices", if (services > 0) plural(services, "service") else "Paste your price list from a spreadsheet", services > 0),
        Stop("medicines", "Medicines", if (medicines > 0) plural(medicines, "medicine") else "The list doctors choose from", medicines > 0),
        Stop("staff", "Staff", if (doctors > 0) "${plural(doctors, "doctor")}, ${n["staff"]} people in all" else "Add at least one doctor. Everyone signs in with their own number", doctors > 0),
        Stop("ambulances", "Ambulances", if (n.n("ambulances") > 0) "${plural(n.n("ambulances"), "ambulance")}. Prices and place" else "Your ambulances, what a trip costs and where you are", n.n("ambulances") > 0).takeIf { "ambulance" in parts },
        Stop("insurers", "Insurers", if (insurers > 0) plural(insurers, "company", "companies") else "Companies you take cashless patients from", insurers > 0).takeIf { "insurance" in parts },
    )
}
/** Setting up is a line to follow, like every other journey here. Each stop fills in once it has what it needs. */
@Composable
fun Setup(id: String?) {
    val app = LocalApp.current; val got = load("setup.get"); val d = doer(); val back = { app.go("setup") }; val x = got.row ?: return Page("Setup") { Loading(got.error) }
    when (id) { "details" -> return Details(x, back); "beds" -> return Wards(x, back); "prices" -> return Prices(false, back); "medicines" -> return Prices(true, back); "staff" -> return Staff(back); "insurers" -> return Insurers(back); "ambulances" -> return Fleet(back) }
    val ready = x.yes("ready"); val list = stops(x); val next = list.find { !it.done }?.key
    Page(if (ready) "Setup" else "Set up your hospital", kick = "Administrator", sub = "${list.size} parts, ${list.count { it.done }} filled in") {
        if (!ready) Muted("Follow the line. You can stop at any point and come back, and change everything later.")
        Block { Column(Modifier.padding(16.dp)) {
            list.forEach { s -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 84.dp).clickable(role = Role.Button) { app.go("setup", s.key) }, Arrangement.spacedBy(16.dp)) {
                Box(Modifier.width(40.dp).fillMaxHeight(), Alignment.TopCenter) { Box(Modifier.width(4.dp).fillMaxHeight().padding(top = 28.dp).background(if (s.done) C.brand else C.hair)); Box(Modifier.padding(top = 12.dp).size(32.dp).clip(CircleShape).background(if (s.done) C.brand else well).border(if (s.done) 0.dp else 4.dp, if (s.done) C.brand else if (s.key == next) C.sun else C.hair, CircleShape), Alignment.Center) { if (s.done) Icon("check", 18.dp, Color.White) } }
                Column(Modifier.weight(1f).padding(vertical = 12.dp)) { Lead(s.name); Muted(s.note) }; Box(Modifier.padding(top = 18.dp)) { Icon("right", 18.dp, C.ink2) }
            } }
            Across(Modifier.padding(top = 4.dp), 16) { Tile("door", ready)
                Grow(8) { Lead(if (ready) "Your hospital is open" else "Open the doors"); if (ready) Muted("Patients can book on the website and the app.") else Btn("Open for patients", if (next != null && next != "insurers") Look.Plain else Look.Line, busy = d.busy != null) { d.run("setup.finish", done = "Your hospital is open") { app.launch { app.reloadInfo() } } } } }
        } }
        Problem(d); if (ready && next != null) Muted("Some stops are still empty. That is fine if you do not need them.")
    }
}
