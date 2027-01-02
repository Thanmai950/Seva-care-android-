package com.sevacare.app.feature.shell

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
import androidx.compose.ui.platform.LocalConfiguration
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.sp
import com.sevacare.app.feature.ambulance.*
import com.sevacare.app.feature.billing.*
import com.sevacare.app.feature.blood.*
import com.sevacare.app.feature.board.*
import com.sevacare.app.feature.clinical.*
import com.sevacare.app.feature.desk.*
import com.sevacare.app.feature.emergency.*
import com.sevacare.app.feature.insurance.*
import com.sevacare.app.feature.manage.*
import com.sevacare.app.feature.money.*
import com.sevacare.app.feature.orders.*
import com.sevacare.app.feature.patient.*
import com.sevacare.app.feature.setup.*
import com.sevacare.app.feature.tests.*
import com.sevacare.app.feature.theatre.*
import com.sevacare.app.feature.work.*
import com.sevacare.app.feature.welcome.Password
import com.sevacare.app.shared.ROLE_NAME
import com.sevacare.app.feature.welcome.SwitchPerson

/** The screen for each tab, and for one thing inside it. */
@Composable
private fun Screen(at: Route) = when (at.key) {
    "home" -> Home(); "emergency" -> Sos(at.id == "book"); "ambulance" -> Ambulance(); "trips" -> Trips(); "book" -> BookPage(); "profile" -> Profile(); "bill" -> MyBill(); "care" -> Care(at.id); "help" -> Help(); "family" -> Family()
    "tasks" -> Tasks(); "work" -> MyWork(); "patients" -> Patients(at.id); "beds" -> Beds(); "theatre" -> Theatre()
    "desk" -> FrontDesk(at.id); "bookings" -> Bookings(); "bills" -> Bills(at.id); "claims" -> Claims(at.id); "insurers" -> Insurers(); "company" -> Company(at.id); "payouts" -> Payouts()
    "orders" -> if (LocalApp.current.role == "pharmacy") Orders() else TestRoom(); "results" -> Results(); "samples" -> Samples(); "ranges" -> Ranges(); "stock" -> Stock(); "blood" -> BloodBank(); "today" -> Overview(); "reports" -> Reports(); "votes" -> Votes()
    "approvals" -> Approvals(); "salaries" -> Salaries(); "spending" -> Spending(); "staff" -> Staff(); "rota" -> Rota(); "activity" -> Activity(); "setup" -> Setup(at.id)
    else -> Register()
}
private enum class Open { Menu, More, Guide, Notices, Password }
fun hatName(h: Hat) = when (h.type) { "staff" -> h.company ?: ROLE_NAME[h.role] ?: ""; "patient" -> "My own care"; else -> "Attender for ${h.name}" }

/** The frame around every screen: a menu on the side on big screens, along the bottom on phones. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Shell() {
    val app = LocalApp.current; val wide = wideScreen
    var open by remember { mutableStateOf<Open?>(null) }
    val tabs = tabsFor(app.hat, app.info) { app.t(it) }; val at = app.at; val kept = rememberSaveableStateHolder()
    BackHandler(app.canGoBack) { app.back() }
    val screen = @Composable { key(app.hat?.key) { kept.SaveableStateProvider("${at.key}/${at.id}") { Screen(at) } } }
    BoxWithConstraints(Modifier.fillMaxSize().background(C.canvas)) {
        val full = maxWidth
        Row {
            if (wide) Side(tabs, at.key) { open = it }
            Column(Modifier.weight(1f)) {
                TopRow(wide) { open = it }; Column(Modifier.padding(horizontal = if (wide) 24.dp else 16.dp), Arrangement.spacedBy(8.dp)) { Connection(); FirstTime { open = Open.Guide } }
                CompositionLocalProvider(LocalRoom provides if (wide) full - 256.dp else full) { val bar = !wide && tabs.size > 1 && !WindowInsets.isImeVisible; Box(Modifier.weight(1f).then(if (bar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) { screen() }; if (bar) Bar(tabs, at.key) { open = Open.More } }
            }
        }
    }
    when (open) {
        Open.More -> Sheet(app.t("more"), { open = null }) { Rows(tabs - barOf(tabs, app.hat) { app.t(it) }.toSet()) { x -> Item({ open = null; app.go(x.key) }) { Tile(x.icon); T(x.label, Modifier.weight(1f), w = 6); Icon("right", 18.dp, C.ink2) } } }
        Open.Guide -> Guide { open = null }
        Open.Notices -> Notices { open = null }
        Open.Password -> Sheet(if (app.me?.yes("password") == true) "Change password" else "Set a password", { open = null }) { Password { open = null } }
        Open.Menu -> Sheet(app.me?.s("name") ?: "", { open = null }) { Account({ open = null }, { open = Open.Password }) { open = Open.Guide } }
        null -> {}
    }
}
/** The white bar on top: which hospital this is, a search on big screens, the news and the person's own account. */
@Composable
private fun TopRow(wide: Boolean, open: (Open) -> Unit) = CompositionLocalProvider(LocalPale provides false) { val app = LocalApp.current; val name = app.me?.s("name") ?: ""; val family = app.hat != null && app.hat?.isStaff == false
    Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = if (wide) 24.dp else 16.dp, vertical = if (wide) 10.dp else 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (wide) { T("SevaCare", size = 18.sp, w = 8, color = C.brand); Box(Modifier.weight(1f).padding(horizontal = 12.dp)) { if (!family && app.hat != null) Find() } }
        else { Logo(32.dp); T(app.info?.s("hospital") ?: "", Modifier.weight(1f), 15.sp, 6, lines = 1) }
        Bell { open(Open.Notices) }
        // A family on a phone has all of this on the Profile page.
        if (wide || !family) Row(Modifier.clip(PILL).clickable(role = Role.Button) { if (family) app.go("profile") else open(Open.Menu) }.semantics(true) { contentDescription = "Your account, $name" }.padding(2.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Face(name, 40.dp)
            if (wide) Column(Modifier.widthIn(max = 170.dp).padding(end = 10.dp).clearAndSetSemantics {}) { T(name, size = 14.sp, w = 6, lines = 1); app.hat?.let { Small(hatName(it), lines = 1) } } }
    }
    Hair()
}
/** The menu of a phone: a white bar under the page, so that it never covers anything, with the open tab in emerald. */
@Composable
private fun Bar(tabs: List<Tab>, at: String, more: () -> Unit) {
    val app = LocalApp.current; val bar = barOf(tabs, app.hat) { app.t(it) }; val rest = tabs - bar.toSet(); val tight = LocalConfiguration.current.screenWidthDp <= 400; val family = app.hat?.isStaff == false
    // Bill, Help and Family are reached from Home, so Home stays lit there.
    val now = if (family && bar.none { it.key == at }) "home" else at
    Column(Modifier.fillMaxWidth().background(Color.White), horizontalAlignment = Alignment.CenterHorizontally) { Hair(); Row(Modifier.widthIn(max = 520.dp).fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 5.dp), Arrangement.spacedBy(if (tight) 0.dp else 4.dp)) {
        @Composable fun one(label: String, icon: String, on: Boolean, press: () -> Unit) = Column(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(16.dp)).background(if (on) C.brand else Color.Transparent).clickable(role = Role.Tab, onClick = press).semantics { selected = on }, Arrangement.spacedBy(1.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Icon(icon, 19.dp, if (on) Color.White else C.ink2); T(label, size = S.small * if (tight) .84f else .92f, w = 5, color = if (on) Color.White else C.ink2, align = TextAlign.Center, lines = 1)
        }
        bar.forEach { x -> one(x.label, x.icon, x.key == now) { app.go(x.key) } }
        if (!family && rest.isNotEmpty()) one(app.t("more"), "more", rest.any { it.key == at }, more)
    } }
}
@Composable
private fun Side(tabs: List<Tab>, at: String, open: (Open) -> Unit) {
    // A phone on its side is not tall enough to keep the last lines in place, so there the whole menu moves.
    val low = LocalConfiguration.current.screenHeightDp < 600; val app = LocalApp.current; val move = rememberScrollState(); val family = app.hat?.isStaff == false
    Column(Modifier.width(256.dp).fillMaxHeight().background(Color.White).navigationBarsPadding().then(if (low) Modifier.verticalScroll(move) else Modifier).padding(horizontal = 16.dp, vertical = if (low) 12.dp else 16.dp), Arrangement.spacedBy(if (low) 10.dp else 18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Logo(); Column(Modifier.weight(1f)) { T(app.info?.s("hospital") ?: "", size = 16.sp, w = 6, lines = 2); app.hat?.let { Small(hatName(it), lines = 1) } } }
        @Composable fun line(icon: String, label: String, on: Boolean = false, role: Role = Role.Tab, press: () -> Unit) { val solid = on && family; val fore = if (solid) Color.White else if (on) C.brandDark else C.ink2
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (solid) C.brand else if (on) Color(0xFFE6F3F0) else Color.Transparent).drawBehind { if (on && !solid) drawRect(C.brand, size = Size(4.dp.toPx(), size.height)) }.clickable(role = role, onClick = press).semantics { if (role == Role.Tab) selected = on }.padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Icon(icon, 20.dp, fore); T(label, Modifier.weight(1f), 14.sp, 5, fore, lines = 1) } }
        Column(if (low) Modifier else Modifier.weight(1f).verticalScroll(move), Arrangement.spacedBy(2.dp)) {
            (if (tabs.size > 8) GROUPS.map { g -> g to tabs.filter { it.group == g } }.filter { it.second.isNotEmpty() } else listOf("" to tabs)).forEach { (name, list) ->
                if (name.isNotEmpty()) Small(name, Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp))
                list.forEach { x -> line(x.icon, x.label, x.key == at) { app.go(x.key) } }
            }
        }
        Column { Hair(); Spacer(Modifier.height(8.dp)); if (app.hat != null) line("question", app.t("howItWorks"), role = Role.Button) { open(Open.Guide) }
            if (app.waiting.isEmpty()) line("out", app.t("signOut"), role = Role.Button) { app.launch { app.leave() } } }
    }
}
/** Language, larger text, the password and signing out. */
@Composable
fun ColumnScope.Account(close: () -> Unit, password: () -> Unit, guide: () -> Unit) {
    val app = LocalApp.current; var switching by remember { mutableStateOf(false) }
    if (switching) SwitchPerson { switching = false }
    var devices by remember { mutableStateOf(false) }; if (devices) Sheet(app.t("devices"), { devices = false }) { Devices() }
    fun leave() { close(); app.launch { app.leave() } }
    if (app.hats.size > 1) Stack(8) { Small(app.t("useAs"), w = 5); app.hats.forEach { h -> Btn(hatName(h), if (h.key == app.hat?.key) Look.Main else Look.Plain, full = true) { close(); app.wear(h) } } }
    Pick(app.t("language"), LANGS, app.lang) { app.changeLang(it) }
    if (app.hat?.isStaff == true) Small("Tasks and the journey are translated. Desk screens are in English.")
    Toggle(app.t("biggerText"), app.big) { app.changeBig(it) }
    LockSwitch()
    val lines = listOfNotNull(if (app.hat != null) Triple("question", app.t("howItWorks"), guide) else null, Triple("lock", if (app.me?.yes("password") == true) "Change password" else "Set a password", password), Triple("shield", app.t("devices")) { devices = true })
    if (app.info?.yes("demo") == true && app.waiting.isEmpty()) Rows(listOf(0)) { Item({ switching = true }) { Tile("family"); Grow { T("Switch person", w = 6); Small("Only in the sample hospital") }; Icon("right", 18.dp, C.ink2) } }
    Rows(lines) { (icon, name, press) -> Item(press) { Tile(icon); T(name, Modifier.weight(1f), w = 6); Icon("right", 18.dp, C.ink2) } }
    if (app.waiting.isNotEmpty()) Sure(app.t("signOut"), "Sign out and lose ${app.waiting.size} not sent", Look.Danger, "out", full = true) { leave() } else Rows(listOf(0)) { Item({ leave() }) { Tile("out", red = true); T(app.t("signOut"), Modifier.weight(1f), w = 6, color = C.bad) } }
    Small("SevaCare", color = C.ink3)
}
