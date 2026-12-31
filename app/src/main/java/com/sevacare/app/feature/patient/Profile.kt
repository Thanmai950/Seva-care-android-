package com.sevacare.app.feature.patient

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.unit.sp
import com.sevacare.app.feature.shell.Account
import com.sevacare.app.feature.shell.Guide
import com.sevacare.app.feature.shell.Notices
import com.sevacare.app.feature.welcome.Password

/** The patient's card, their family, their last readings, and everything about the account. */
@Composable
fun Profile() {
    val app = LocalApp.current; var open by remember { mutableStateOf("") }; val home = load("home", app.ofPatient); val family = load("family.list", app.ofPatient); val health = app.hat?.type == "patient" || app.hat?.canMedical == true; val got = load("care", app.ofPatient.takeIf { health }); val care = got.row
    // Everything is drawn at once, so a line does not move away from the finger that is about to press it.
    val ready = listOfNotNull(home, family, got.takeIf { health }).all { it.data != null || it.error != null }
    Page(app.t("profile"), sub = app.info?.s("hospital")) { if (!ready) Loading() else Columns({
        home.row?.row("patient")?.let { p -> Ticket { Across(top = true) { Grow(2) { Small(app.t("activePatient")); T(p.s("name"), size = 19.sp, heading = true); T(p.s("uhid"), w = 5, color = C.onBrand); care?.get("blood")?.let { T("${app.t("bloodGroup")} $it", color = C.onBrand) } }
            Box(Modifier.clickable(role = Role.Button, onClickLabel = app.t("showCode")) { open = "code" }) { Qr(p.s("uhid"), 96.dp) } } } }
        if (family.data != null) Section(app.t("family"), { Btn(app.t("see"), Look.Quiet, a11y = "${app.t("see")}, ${app.t("family")}") { app.go("family") } }) { if (family.rows.isEmpty()) Muted(app.t("familySub")) else Tiles(family.rows, 140.dp, 10) { a -> Row(Modifier.background(C.floor, CARD).padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Face(a.s("name"), 40.dp); Grow { T(a.s("name"), size = 14.sp, w = 6); Small(a.s("relation")) } } } }
        care?.rows("vitals")?.firstOrNull()?.let { v -> Section(app.t("readings")) { Reads { v["sys"]?.let { add(app.t("bloodPressure"), "$it/${v["dia"]}") }; v["pulse"]?.let { add(app.t("pulse"), it) } } } }
    }, {
        Section(app.t("more")) { Rows(ways() + Tab("", app.t("notices"), "bell", "")) { x -> Item({ if (x.key.isEmpty()) open = "news" else app.go(x.key) }) { Tile(x.icon); T(x.label, Modifier.weight(1f), w = 6); Icon("right", 18.dp, C.ink2) } } }
        Card { Account({}, { open = "password" }) { open = "guide" } }
    }) }
    when (open) { "code" -> MyCode { open = "" }; "news" -> Notices { open = "" }; "guide" -> Guide { open = "" }; "password" -> Sheet(if (app.me?.yes("password") == true) "Change password" else "Set a password", { open = "" }) { Password { open = "" } } }
}
