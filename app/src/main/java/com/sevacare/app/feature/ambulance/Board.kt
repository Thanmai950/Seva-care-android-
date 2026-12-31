package com.sevacare.app.feature.ambulance

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import com.sevacare.app.feature.emergency.BookAmbulance
import com.sevacare.app.feature.emergency.URGENT_NEEDS

val CAR_KIND = mapOf("transport" to "Patient transport", "basic" to "Oxygen and first aid", "icu" to "Intensive care")
private val STATUS = mapOf("asked" to "Not sent yet", "sent" to "Driver told", "going" to "Going to the patient", "there" to "With the patient", "moving" to "Patient inside", "done" to "Finished")
private val MOVE = mapOf("walk" to "Walks", "wheelchair" to "Wheelchair", "stretcher" to "Lying down")
private val AWAKE = mapOf("yes" to "Awake", "drowsy" to "Sleepy, confused", "no" to "Not awake")
private val BREATH = mapOf("well" to "breathing well", "hard" to "breathing with difficulty", "no" to "not breathing")
/** Said the short way, for the people who read it in a hurry. */
private fun stateLine(s: Row) = join(AWAKE[s["awake"]], BREATH[s["breathing"]], if (s.yes("bleeding")) "bleeding a lot" else null, s["pulse"]?.let { "pulse $it" }, s["spo2"]?.let { "oxygen $it%" }) + (s["note"]?.let { ". $it" } ?: "")

/** The front desk sends ambulances from here. Nurses and doctors see who is coming in and say where the team waits. */
@Composable
fun Ambulance() {
    val app = LocalApp.current; val context = LocalContext.current; val desk = app.role == "reception"; val got = load("ambulance.board"); val near = load("emergency.near", NOTHING.takeIf { desk }); var open by remember { mutableStateOf<Pair<String, Row>?>(null) }
    val all = got.row; val limit = all?.n("limit") ?: 3; val trips = all?.rows("trips") ?: emptyList()
    fun far(x: Row) = (x.num("whenAt") ?: 0) > Clock.now + 3_600_000
    val asked = trips.filter { it["status"] == "asked" && !far(it) }; val ahead = trips.filter { it["status"] in listOf("asked", "sent") && far(it) }; val road = trips.filter { it["status"] != "asked" && it !in ahead }; val late = asked.count { it.yes("urgent") && since(it.n("createdAt")) >= limit }
    fun at(what: String, x: Row = Row(NOTHING)): () -> Unit = { open = what to x }
    Page("Ambulance", sub = if (desk) "Emergencies first, then booked trips" else "Patients on their way to you", alert = if (late > 0) "${plural(late, "emergency", "emergencies")} waiting too long" else null, aside = if (desk) ({ Btn("Book for a caller", icon = "plus", press = at("book")) }) else null) { Show(got) { d ->
        if (!desk) { if (trips.isEmpty()) Empty("No ambulance is on its way here now", "ambulance")
            trips.forEach { x -> key(x.id) { TripRow(x, limit) { if (x["ready"] == null) Btn("Team ready", icon = "check", a11y = "Team ready for ${x["name"]}", press = at("ready", x)) else Btn("Change the place", Look.Line, a11y = "Change the place for ${x["name"]}", press = at("ready", x)) } } } }
        else { val cars = d.rows("vehicles")
            Stats(Stat("Waiting to be sent", "${asked.size}", "alert", if (asked.isEmpty()) "Nobody is waiting" else "Answer an emergency in $limit minutes", lit = true), Stat("On the road", "${road.size}", "ambulance"), Stat("Free ambulances", "${cars.count { it["trip"] == null }}", "check", "of ${cars.size}"), Stat("Emergency beds free", d.s("icu"), "bed"))
            Columns({
                Section("To send now, ${asked.size}") { if (asked.isEmpty()) Empty("Every request has an ambulance"); asked.forEach { x -> key(x.id) { TripRow(x, limit) { Btn("Choose an ambulance", icon = "ambulance", a11y = "Choose an ambulance for ${x["name"]}", press = at("send", x)); Btn("Cancel", Look.Quiet, a11y = "Cancel the trip of ${x["name"]}", press = at("cancel", x)) } } } }
                Section("On the road, ${road.size}") { if (road.isEmpty()) Muted("No ambulance is out now"); road.forEach { x -> key(x.id) { TripRow(x, limit) {
                    if (x["status"] == "sent") { Btn("Change", Look.Line, a11y = "Change the ambulance for ${x["name"]}", press = at("send", x)); Btn("Cancel", Look.Quiet, a11y = "Cancel the trip of ${x["name"]}", press = at("cancel", x)) }
                    if (x["way"] == "in" && x["ready"] == null && x["status"] != "sent") Btn("Team ready", Look.Line, "check", a11y = "Team ready for ${x["name"]}", press = at("ready", x)); if (x.row("patient") == null) Btn("Join to a patient", Look.Quiet, press = at("link", x)) } } } }
            }, {
                Section("Booked ahead, ${ahead.size}") { if (ahead.isEmpty()) Muted("Nothing is booked ahead"); ahead.forEach { x -> key(x.id) { TripRow(x, limit) { val has = x["vehicle"] != null; Btn(if (has) "Change" else "Choose an ambulance", if (has) Look.Line else Look.Main, a11y = "Choose an ambulance for ${x["name"]}", press = at("send", x)); Btn("Cancel", Look.Quiet, a11y = "Cancel the trip of ${x["name"]}", press = at("cancel", x)) } } } }
                val unpaid = d.rows("unpaid"); if (unpaid.isNotEmpty()) Section("Fares to collect, ${unpaid.size}") { Rows(unpaid) { x -> Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) { T("${x["name"]}, ${rupees(x.n("fare"))}", w = 6); Small("${x["tripKm"]} km, ${dayTime(x.n("doneAt"))}"); Wrap { Btn("Collect", Look.Line, a11y = "Collect the fare of ${x["name"]}", press = at("pay", x)); Btn("Join to a patient", Look.Quiet, a11y = "Join ${x["name"]} to a patient", press = at("link", x)) } } } }
                Section("Ambulances") { if (cars.isEmpty()) Muted("No ambulances yet. The administrator adds them under Setup"); Rows(cars) { v -> Item { Tile("ambulance"); Grow { T(v.s("number"), w = 6); Small(CAR_KIND[v["kind"]] ?: "") }; Tag(v["trip"]?.let { "Out, $it" } ?: "Free", if (v["trip"] != null) Tone.Warn else Tone.Good) } } }
                val men = d.rows("drivers"); Section("Drivers") { if (men.isEmpty()) Muted("No drivers yet. The administrator adds them under Staff"); Rows(men) { x -> Item { Face(x.s("name")); Grow { T(x.s("name"), w = 6); Small(x["trip"]?.let { "On trip $it" } ?: if (x.yes("on")) "On duty, free" else "Not marked on duty") }; IconBtn("phone", "Call ${x["name"]}", C.brand) { dial(context, x.s("phone")) } } } }
                val today = d.rows("today"); if (today.isNotEmpty()) Section("Finished today, ${today.size}") { Rows(today) { x -> Item { Grow { T(x.s("name"), w = 6); Small("${x["vehicle"]}, ${x["tripKm"]} km, ${clockTime(x.n("doneAt"))}") }; T(rupees(x.n("fare")), w = 6) } } }
            })
        }
    } }
    val shut = { open = null }
    open?.let { (what, x) -> when (what) {
        "send" -> Sheet("Ambulance for ${x["name"]}", shut) { all?.let { SendTrip(x, it, shut) } }
        "link" -> Sheet("Whose trip was ${x["code"]}?", shut) { LinkTrip(x, shut) }
        "cancel" -> Sheet("Cancel the trip of ${x["name"]}", shut) { val d = doer(); var why by typing(); Field("Reason", why, { why = it }, "The family sees this", max = 200); Send(d, "Cancel this trip", why.isNotBlank(), Look.Danger) { d.run("ambulance.cancel", obj("id" to x.id, "reason" to why), "Cancelled") { shut() } } }
        "ready" -> Sheet("Where is the team waiting?", shut) { val d = doer(); var spot by typing(); Pick("Place", listOf("Emergency entrance", "Emergency bed 1", "Emergency bed 2", "ICU", "Labour room").map { it to it }, spot) { spot = it }; Field("Or write it", spot, { spot = it }, "The driver and the family see this", max = 80); Send(d, "Team ready", spot.isNotBlank()) { d.run("ambulance.ready", obj("id" to x.id, "place" to spot), "The driver and the family are told") { shut() } } }
        "pay" -> Sheet("Fare of ${x["name"]}, ${rupees(x.n("fare"))}", shut) { val d = doer(); var by by typing(); Pick("Paid by", listOf("cash" to "Cash", "upi" to "UPI", "card" to "Card"), by) { by = it }; Send(d, "Mark as paid", by.isNotEmpty()) { d.run("ambulance.paid", obj("id" to x.id, "method" to by), "Fare received") { shut() } } }
        "book" -> Sheet("Book for a caller", shut) { Caller(near.row?.row("fares"), shut) }
    } }
}
/** One request or trip, for the desk and for the team that waits for it. */
@Composable
private fun TripRow(x: Row, limit: Long, acts: @Composable FlowRowScope.() -> Unit) {
    val app = LocalApp.current; val context = LocalContext.current; val status = x.s("status"); val hot = x.yes("urgent") && status == "asked"
    Card(if (hot) C.coral else C.hair, hot) {
        Ends { Wrap(6) { if (x.yes("urgent")) Tag("Emergency", Tone.Bad, "alert"); val at = x.num("whenAt"); if (at != null) Tag(dayTime(at), icon = "calendar") else if (status == "asked") Wait(x.n("createdAt"), limit.takeIf { x.yes("urgent") }); Tag(STATUS[status] ?: "", if (status == "asked") Tone.Warn else Tone.Good) }; Small(x.s("code")) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Lead(join(x["name"], x["need"]?.let { lower(app.t("e_$it")) })); T((if (x["way"] == "in") "To the hospital" else "Home from the hospital") + (x["address"]?.let { ". $it" } ?: ""))
            join(x["km"]?.let { "$it km" }, MOVE[x["move"]], if (x.yes("oxygen")) "needs oxygen" else null, x["wanted"]?.let { "asked for ${lower(CAR_KIND[it] ?: "")}" }).takeIf { it.isNotEmpty() }?.let { Small(it) }; x["note"]?.let { T(it, size = S.small) }; x["from"]?.let { Small("Sent to us by $it", w = 6) }
            x.row("patient")?.let { p -> Small(join(p["uhid"], p["blood"]?.let { "blood group $it" }, p.texts("allergies").takeIf { it.isNotEmpty() }?.let { "allergic to ${it.joinToString(", ")}" })) } }
        x["vehicle"]?.let { v -> Across { Tile("ambulance"); Grow { T(v, w = 6); Small(join(x["driver"], CAR_KIND[x["kind"]])) }; minutesTo(x, Clock.now)?.let { m -> Column(horizontalAlignment = Alignment.End) { T("${m.coerceAtLeast(1)} min", size = S.title, w = 6); Small(if (status == "moving") "until arrival" else "to the patient") } } } }
        x.row("state")?.let { s -> Notice(if (s["awake"] != "yes" || s["breathing"] != "well" || s.yes("bleeding")) Tone.Bad else Tone.Good, "care") { T(stateLine(s)); Small("From the ambulance, ${clockTime(s.n("at"))}") } }
        x["ready"]?.let { Tag("Team ready at $it", Tone.Good, "check") }
        Wrap { acts(); Btn("Call", Look.Plain, "phone", a11y = "Call ${x["name"]}") { dial(context, x.s("phone")) }; x["driverPhone"]?.let { p -> Btn("Driver", Look.Plain, "phone", a11y = "Call driver ${x["driver"]}") { dial(context, p) } }; wayTo(x)?.let { m -> Btn("Map", Look.Plain, "pin") { browse(context, m) } } }
    }
}
/** Which ambulance, and who drives it. Free ones come first and are chosen already, so an emergency takes two presses. */
@Composable
private fun SendTrip(x: Row, board: Row, done: () -> Unit) {
    val d = doer(); val later = (x.num("whenAt") ?: 0) > Clock.now + 3_600_000
    fun open(y: Row) = y["trip"] == null || y["trip"] == x["code"] || later
    val best = x["wanted"] ?: if (x.yes("urgent")) (if (x["need"] in listOf("chest", "breath", "faint", "stroke")) "icu" else "basic") else "transport"
    val cars = board.rows("vehicles").filter(::open).sortedBy { if (it["kind"] == best) 0 else 1 }.map { it.id to "${it["number"]}, ${lower(CAR_KIND[it["kind"]] ?: "")}" }; val men = board.rows("drivers").filter(::open).map { it.id to if (it.yes("on")) "${it["name"]}, on duty" else it.s("name") }
    var car by typing(cars.firstOrNull()?.first ?: ""); var man by typing(men.firstOrNull()?.first ?: ""); var min by typing(x["minutes"] ?: ""); val now = x["way"] == "in" && x["whenAt"] == null
    if (cars.isEmpty()) Notice("No ambulance is free. Call another hospital, or tell the caller to call 108") else Pick("Ambulance", cars, car) { car = it }
    if (men.isEmpty()) Notice("No driver is free. Add drivers under Staff, or tell the caller to call 108") else Pick("Driver", men, man) { man = it }
    if (now) Field("Minutes until it is there", min, { min = it }, x["km"]?.let { "Worked out from $it km" } ?: "The family sees this", Keys.Number, max = 3); Problem(d)
    Btn("Send the ambulance", icon = "ambulance", full = true, busy = d.busy != null, on = car.isNotEmpty() && man.isNotEmpty()) { d.run("ambulance.send", some("id" to x.id, "vehicleId" to car, "driverId" to man, "minutes" to min.toLongOrNull()?.takeIf { it > 0 }), "The driver has the trip") { done() } }
}
/** Joins a trip to someone's file, so that the fare goes on their bill. */
@Composable
private fun LinkTrip(x: Row, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var q by typing(x.s("phone")); val found = load("patients.search", obj("q" to q).takeIf { q.trim().length > 2 })
    Search(q, { q = it }, "Find the patient", "Name, phone number or hospital number"); if (found.data != null && found.rows.isEmpty()) Muted("No match. Register them at the front desk first")
    Rows(found.rows) { p -> Item({ d.run("ambulance.link", obj("id" to x.id, "patientId" to p.id)) { r -> app.say(if (r.row()?.yes("billed") == true) "Joined. The fare is on the bill" else "Joined to the patient"); done() } }, on = d.busy == null) { Face(p.s("name")); Grow { T(p.s("name"), w = 6); Small(join(p["uhid"], p["phone"])) } } }; Problem(d)
}
/** Someone is on the phone. In an emergency only the place and a number are needed. */
@Composable
private fun Caller(fares: Row?, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); var later by remember { mutableStateOf(false) }; var who by typing(); var phone by typing(); var where by typing(); var need by remember { mutableStateOf<String?>(null) }
    if (later && fares != null) return BookAmbulance(fares, listOf("" to "Someone else"), null, done)
    Muted("Is it an emergency? Then only the place and a phone number are needed."); Field("Name, if known", who, { who = it }, max = 80); Field("Phone of the caller", phone, { phone = it }, keys = Keys.Phone, max = 14, prefix = "+91"); Field("Address and landmark", where, { where = it }, many = true, max = 300); Pick("What happened?", URGENT_NEEDS.map { it to app.t("e_$it") }, need) { need = it }; Problem(d)
    Btn("Add as an emergency", icon = "alert", full = true, busy = d.busy != null, on = phone.length >= 10 && where.isNotBlank()) { d.run("ambulance.ask", some("urgent" to true, "name" to who.trim().ifEmpty { "Name not known" }, "phone" to phone, "address" to where, "need" to need), "Added. Now choose an ambulance") { done() } }
    if (fares != null) Btn("Not urgent, choose a time", Look.Plain, "calendar", full = true) { later = true }
}
