package com.sevacare.app.feature.setup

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
import com.sevacare.app.feature.ambulance.CAR_KIND

/** The hospital's own ambulances, what a trip costs, and where the hospital is, so that the nearest one can be found. */
@Composable
fun Fleet(back: () -> Unit) { val got = load("fleet.get"); var item by remember { mutableStateOf<Row?>(null) }
    Page("Ambulances", back, kick = "Setup", aside = { Btn("Add an ambulance", icon = "plus") { item = Row(NOTHING) } }) { Show(got) { x -> Columns({
        Section("Your ambulances") { val cars = x.rows("vehicles"); if (cars.isEmpty()) Empty("Add the ambulances you own or hire", "ambulance"); Rows(cars) { v -> Item({ item = v }) { Tile("ambulance"); Grow { T(v.s("number"), w = 6); Small(CAR_KIND[v["kind"]] ?: "") }; if (v.yes("busy")) Tag("On a trip", Tone.Warn); Icon("right", 18.dp, C.ink2) } }; if (x.n("drivers") == 0L) Notice("Add at least one ambulance driver under Staff", Tone.Warn) }
    }, { Prices(x, back) }) } }
    item?.let { v -> val old = v["number"]; Sheet(if (old != null) "Change $old" else "Add an ambulance", { item = null }) { val d = doer(); var number by typing(old ?: ""); var kind by typing(v["kind"] ?: "basic")
        Field("Number on the plate", number, { number = it }, "For example KA 05 AB 1108", Keys.Capitals, max = 14); Pick("What is inside?", CAR_KIND.toList(), kind) { kind = it }; Problem(d)
        Btn("Save", full = true, on = number.trim().length >= 6, busy = d.busy == "vehicle.save") { d.run("vehicle.save", some("id" to v["id"], "number" to number, "kind" to kind), "Saved") { item = null } }
        if (old != null) Sure("Take it off the list", "Press again to take it off", Look.Quiet, busy = d.busy == "vehicle.remove") { d.run("vehicle.remove", obj("id" to v.id), "Taken off the list") { item = null } } } }
}
@Composable
private fun Prices(x: Row, done: () -> Unit) {
    val d = doer(); val where = whereabouts(); val f = x.row("fares") ?: Row(NOTHING); var transport by typing(typed(f.num("transport"))); var basic by typing(typed(f.num("basic"))); var icu by typing(typed(f.num("icu"))); var free by typing(f.s("freeKm")); var km by typing(typed(f.num("km"))); var lat by typing(x["lat"] ?: ""); var lng by typing(x["lng"] ?: "")
    fun at(v: String) = v.trim().toDoubleOrNull()
    val ok = listOf(transport, basic, icu, km).all { toPaise(it) != null } && free.isNotEmpty() && lat.isBlank() == lng.isBlank() && (lat.isBlank() || at(lat) != null && at(lng) != null)
    @Composable fun money(label: String, value: String, set: (String) -> Unit) = Field(label, value, set, keys = Keys.Decimal, prefix = "₹")
    Section("What a trip costs") { money("Patient transport", transport) { transport = it }; money("With oxygen and first aid", basic) { basic = it }; money("With intensive care", icu) { icu = it }; Field("Km included", free, { free = it }, keys = Keys.Number); money("Each further km", km) { km = it } }
    Section("Where the hospital is") { Muted("Needed to find the nearest hospital and to work out the minutes. Press the button while you are at the hospital, or copy the two numbers from a map."); Btn("Use this place", Look.Line, "pin", where.busy) { where.find { p -> lat = "%.5f".format(java.util.Locale.ENGLISH, p.lat); lng = "%.5f".format(java.util.Locale.ENGLISH, p.lng) } }
        if (where.failed) Notice("We could not read the location. Copy the two numbers from a map", Tone.Warn, "pin"); Field("Latitude", lat, { lat = it }); Field("Longitude", lng, { lng = it }) }
    Problem(d); Btn("Save prices and place", on = ok, busy = d.busy != null) { d.run("fleet.save", obj("transport" to toPaise(transport), "basic" to toPaise(basic), "icu" to toPaise(icu), "km" to toPaise(km), "freeKm" to free.toLongOrNull(), "lat" to at(lat), "lng" to at(lng)), "Saved") { done() } }
}
