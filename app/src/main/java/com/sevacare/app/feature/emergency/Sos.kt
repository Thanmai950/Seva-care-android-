package com.sevacare.app.feature.emergency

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
import androidx.compose.foundation.selection.selectable
import java.time.LocalDateTime
import java.time.ZoneOffset

/** +91 is written in front of the box, so a saved number loses its own. */
fun ownPhone(app: Session) = (app.me?.s("phone") ?: "").replace(Regex("^\\+?91(?=\\d{10}$)"), "")

/**
 * Help in an emergency, for anyone. Calling 108 comes first, because it needs nothing but a phone. Below it, one press asks the nearest
 * connected hospital for an ambulance, and the same page then follows it. Before signing in, `out` is set and the page shows the numbers and the first aid.
 */
@Composable
fun Sos(booking: Boolean = false, out: (() -> Unit)? = null) {
    val app = LocalApp.current; val inside = out == null; val d = doer(); val where = whereabouts(); val here = where.place
    val asked = load("emergency.near", here?.let { obj("lat" to it.lat, "lng" to it.lng) } ?: NOTHING); val mine = load("ambulance.mine", NOTHING.takeIf { inside })
    // The list stays while a better one loads, so that what someone has typed does not go away.
    var kept by remember { mutableStateOf<Row?>(null) }; LaunchedEffect(asked.row) { asked.row?.let { kept = it } }; val near = asked.row ?: kept
    val open = mine.row?.rows("open") ?: emptyList(); val urgent = open.find { it.yes("urgent") }
    fun far(x: Row) = (x.num("whenAt") ?: 0) > Clock.now + 3_600_000 && x["status"] in listOf("asked", "sent")
    val people = remember(app.hats, app.lang) { app.hats.filter { it.patientId != null }.map { it.patientId!! to if (it.type == "patient") app.me?.s("name") ?: it.name else it.name }.distinctBy { it.first } + ("" to app.t("someoneElse")) }
    var who by typing(app.pid); var name by typing(); var address by typing(); var phone by typing(ownPhone(app)); var need by remember { mutableStateOf<String?>(null) }; var hospital by remember { mutableStateOf<String?>(null) }; var book by remember { mutableStateOf(booking) }
    val chosen = near?.rows("hospitals")?.find { it.id == hospital && it.n("free") > 0 }; val scroll = rememberScrollState()
    Page(app.t("sos"), out ?: if (app.hat == null) ({ app.back() }) else null, sub = app.t("sosSub"), scroll = scroll) {
        Call108()
        if (near == null) { Loading(asked.error); FirstAid() } else Columns({
            open.filter { !far(it) }.forEach { x -> key(x.id) { TripCard(x) } }
            if (inside && near.row("fares") != null) Card(press = { book = true }) { Across { Tile("calendar"); Grow { Lead(app.t("bookLater")); Small(app.t("bookLaterSub")) }; Icon("right", 18.dp, C.ink2) } }
            if (!inside) Card { Lead(app.t("signToSend")); Muted(app.t("shareNote")); Btn(app.t("signToSend"), icon = "ambulance", full = true) { out!!() }; FindMe(where) }
            else if (urgent == null) Card {
                Pick(app.t("whatHappened"), URGENT_NEEDS.map { it to app.t("e_$it") }, need) { need = it }
                if (people.size > 1) Pick(app.t("whoFor"), people, who) { who = it }; if (who.isEmpty()) Field(app.t("theirName"), name, { name = it }, max = 80)
                Stack(6) { Small(app.t("whereComing"), w = 5); FindMe(where) }
                Field(app.t("landmark"), address, { address = it }, max = 300); Field(app.t("callOn"), phone, { phone = it }, keys = Keys.Phone, max = 14, prefix = "+91"); Problem(d)
                if (near["best"] != null || chosen != null) Sure(if (chosen != null) app.t("sendFrom", "x" to chosen.s("name")) else app.t("sendNearest"), app.t("sureSend"), icon = "ambulance", full = true, busy = d.busy != null, on = phone.length >= 10 && (here != null || address.isNotBlank())) {
                    d.run("ambulance.ask", some("urgent" to true, "need" to need, "patientId" to who.ifEmpty { null }, "name" to if (who.isEmpty()) name.trim().ifEmpty { "Name not known" } else people.first { it.first == who }.second, "phone" to phone, "address" to address.trim().ifEmpty { null }, "lat" to here?.lat, "lng" to here?.lng, "hospital" to chosen?.id), app.t("ambAsked")) { hospital = null; app.launch { scroll.scrollTo(0) } }
                } else Notice(app.t("allOut"))
                Small("${app.t("shareNote")} ${app.t("payAfter")}")
            }
            open.filter(::far).forEach { x -> key(x.id) { TripCard(x) } }
        }, {
            urgent?.let { FirstAid(it["need"] ?: "other") }
            if (inside && urgent == null) Near(near, { hospital = it }, hospital) else Near(near)
            if (urgent == null) FirstAid(need)
            mine.row?.rows("past")?.takeIf { it.isNotEmpty() }?.let { past -> Section(app.t("earlierTrips")) { Rows(past) { x -> Item { Tile("ambulance"); Grow { T("${x["name"]}, ${dayTime(x.num("doneAt") ?: x.n("createdAt"))}", w = 6); Small("${x["hospital"]}. " + if (x["status"] == "cancelled") join(app.t("a_cancelled"), x["reason"]) else app.t(if (x["way"] == "in") "toHospital" else "toHome"))
                x.num("fare")?.takeIf { it > 0 }?.let { Small(app.t(if (x.yes("paid")) "farePaid" else if (x.yes("onBill")) "fareBill" else "fareIs", "x" to rupees(it)), w = 6) } } } } } }
        })
    }
    if (book) near?.row("fares")?.let { f -> Sheet(app.t("bookLater"), { book = false }) { BookAmbulance(f, people, here) { book = false } } }
}
@Composable
private fun FindMe(where: Whereabouts) {
    val app = LocalApp.current
    if (where.place != null) Notice(Tone.Good, "pin") { T(app.t("placeFound"), w = 6); if (where.sample) Small("Sample hospital: a place in Bengaluru, 2 km away") } else Btn(app.t("myPlace"), Look.Line, "pin", where.busy, full = true) { where.find() }
    if (where.failed) Notice(app.t("placeOff"), Tone.Warn, "pin")
}
/** An ambulance for a known time: to a check-up or a scan, or home after a stay. Families use it, and the front desk for someone on the phone. */
@Composable
fun BookAmbulance(fares: Row, people: List<Option>, here: Place?, done: () -> Unit) {
    val app = LocalApp.current; val d = doer(); val family = app.hat?.isStaff != true
    var who by typing(people.firstOrNull()?.first ?: ""); var name by typing(); var way by typing("in"); var day by typing(dayPlus(today(), 1)); var time by typing("10:00"); var address by typing(); var phone by typing(if (family) ownPhone(app) else ""); var move by typing("wheelchair"); var oxygen by remember { mutableStateOf(false) }; var kind by typing("transport"); var note by typing()
    if (people.size > 1) Pick(app.t("whoFor"), people, who) { who = it }; if (who.isEmpty()) Field(app.t("theirName"), name, { name = it }, max = 80)
    Pick(app.t("whichWay"), listOf("in" to app.t("toHospital"), "home" to app.t("toHome")), way) { way = it }
    DateField(app.t("dayWord"), day, { day = it }, min = today(), max = dayPlus(today(), 29)); TimeField(app.t("timeWord"), time, { time = it })
    Field(app.t("landmark"), address, { address = it }, many = true, max = 300); Field(app.t("callOn"), phone, { phone = it }, keys = Keys.Phone, max = 14, prefix = "+91")
    Pick(app.t("canMove"), listOf("walk", "wheelchair", "stretcher").map { it to app.t("mv_$it") }, move) { move = it }; Toggle(app.t("needOxygen"), oxygen) { oxygen = it; if (it && kind == "transport") kind = "basic" }
    Stack(8) { Small(app.t("ambulance"), w = 5); KINDS_OF_CAR.forEach { (k, icon) -> val on = kind == k; val can = !(oxygen && k == "transport")
        Row(Modifier.fillMaxWidth().clip(CARD).background(if (on) C.mintSoft else well).then(if (on) Modifier.border(2.dp, C.brand, CARD) else Modifier).selectable(on, can, Role.RadioButton) { kind = k }.padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Tile(icon, lit = on); Grow { T(app.t("v_$k"), w = 6, color = if (can) C.ink else C.ink3); Small(app.t("fareFrom", "x" to rupees(fares.n(k)), "y" to fares.n("freeKm"), "z" to rupees(fares.n("km")))) } } } }
    Field(app.t("noteOpt"), note, { note = it }, max = 300); Small(app.t("payAfter")); Problem(d)
    Btn(app.t("bookIt"), icon = "ambulance", full = true, busy = d.busy != null, on = day.isNotEmpty() && time.isNotEmpty() && address.isNotBlank() && phone.length >= 10 && (who.isNotEmpty() || name.isNotBlank())) {
        val at = LocalDateTime.parse("${day}T$time").toInstant(ZoneOffset.ofHoursMinutes(5, 30)).toEpochMilli(); val from = here.takeIf { way == "in" && family }
        d.run("ambulance.ask", some("urgent" to false, "way" to way, "at" to at, "kind" to kind, "patientId" to who.ifEmpty { null }, "name" to (people.find { it.first == who && who.isNotEmpty() }?.second ?: name), "phone" to phone, "address" to address, "lat" to from?.lat, "lng" to from?.lng, "move" to move, "oxygen" to oxygen, "note" to note), app.t("ambAsked")) { done() }
    }
}
