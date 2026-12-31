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
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.sp
import com.sevacare.app.feature.billing.*
import com.sevacare.app.feature.blood.*
import com.sevacare.app.feature.board.*
import com.sevacare.app.feature.clinical.*
import com.sevacare.app.feature.desk.*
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

/** The screen for each tab, and for one thing inside it. */
@Composable
private fun Screen(at: Route) = when (at.key) {
    "home" -> Home(); "bill" -> MyBill(); "care" -> Care(at.id); "help" -> Help(); "family" -> Family()
    "tasks" -> Tasks(); "work" -> MyWork(); "patients" -> Patients(at.id); "beds" -> Beds(); "theatre" -> Theatre()
    "desk" -> FrontDesk(); "bookings" -> Bookings(); "bills" -> Bills(at.id); "claims" -> Claims(at.id); "insurers" -> Insurers()
    "orders" -> if (LocalApp.current.role == "pharmacy") Orders() else TestRoom(); "results" -> Results(); "samples" -> Samples(); "ranges" -> Ranges(); "stock" -> Stock(); "blood" -> BloodBank(); "today" -> Overview(); "reports" -> Reports(); "votes" -> Votes()
    "approvals" -> Approvals(); "salaries" -> Salaries(); "spending" -> Spending(); "staff" -> Staff(); "rota" -> Rota(); "activity" -> Activity(); "setup" -> Setup(at.id)
    else -> Register()
}
private enum class Open { Menu, More, Guide, Notices, Password }
private fun hatName(h: Hat) = when (h.type) { "staff" -> ROLE_NAME[h.role] ?: ""; "patient" -> "My own care"; else -> "Attender for ${h.name}" }

/** The frame around every screen: a menu on the side on big screens, along the bottom on phones. */
@Composable
fun Shell() {
    val app = LocalApp.current; val wide = wideScreen
    var open by remember { mutableStateOf<Open?>(null) }
    val tabs = tabsFor(app.hat, app.info) { app.t(it) }; val at = app.at; val kept = rememberSaveableStateHolder()
    BackHandler(app.canGoBack) { app.back() }
    val strips = @Composable { Connection(); FirstTime { open = Open.Guide } }
    val screen = @Composable { key(app.hat?.key) { kept.SaveableStateProvider("${at.key}/${at.id}") { Screen(at) } } }
    BoxWithConstraints(Modifier.fillMaxSize().background(if (wide) C.floor else Color.White)) {
        val full = maxWidth
        if (wide) Row {
            Side(tabs, at.key) { open = it }
            CompositionLocalProvider(LocalRoom provides full - 256.dp) { Column(Modifier.weight(1f)) { strips(); Box(Modifier.weight(1f)) { screen() } } }
        } else {
            val top = @Composable { Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { TopRow { open = it }; strips() } }
            CompositionLocalProvider(LocalRoom provides full, LocalTop provides top) { screen() }
            if (tabs.size > 1) Bar(tabs, at.key, Modifier.align(Alignment.BottomCenter)) { open = Open.More }
        }
    }
    when (open) {
        Open.More -> Sheet(app.t("more"), { open = null }) { Rows(tabs.drop(4)) { x -> Item({ open = null; app.go(x.key) }) { Tile(x.icon); T(x.label, Modifier.weight(1f), w = 6); Icon("right", 18.dp, C.ink2) } } }
        Open.Guide -> Guide { open = null }
        Open.Notices -> Notices { open = null }
        Open.Password -> Sheet(if (app.me?.yes("password") == true) "Change password" else "Set a password", { open = null }) { Password { open = null } }
        Open.Menu -> Account({ open = null }, { open = Open.Password }) { open = Open.Guide }
        null -> {}
    }
}
/** On a phone: which hospital this is, the news and the person's own account. */
@Composable
private fun TopRow(open: (Open) -> Unit) = Across(gap = 8) {
    val app = LocalApp.current; val name = app.me?.s("name") ?: ""
    Box(Modifier.weight(1f)) { Row(Modifier.background(C.brandDark, PILL).padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.size(8.dp).background(C.sun, CircleShape)); T(app.info?.s("hospital") ?: "", size = S.small, w = 5, lines = 1) } }
    Bell { open(Open.Notices) }
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { open(Open.Menu) }.semantics { contentDescription = "Your account, $name" }, Alignment.Center) { Face(name, 44.dp, lime = true) }
}
/** The menu of a phone: a green pill that floats over the page, with the open tab in lime. */
@Composable
private fun Bar(tabs: List<Tab>, at: String, modifier: Modifier, more: () -> Unit) {
    val app = LocalApp.current; val bar = if (tabs.size > 5) tabs.take(4) else tabs; val rest = tabs.drop(bar.size); val tight = LocalConfiguration.current.screenWidthDp <= 400
    Row(modifier.widthIn(max = 480.dp).fillMaxWidth().navigationBarsPadding().padding(start = if (tight) 8.dp else 16.dp, end = if (tight) 8.dp else 16.dp, bottom = 12.dp).shadow(10.dp, RoundedCornerShape(32.dp)).background(C.brand, RoundedCornerShape(32.dp)).padding(5.dp), Arrangement.spacedBy(2.dp)) {
        @Composable fun one(label: String, icon: String, on: Boolean, press: () -> Unit) = Column(Modifier.weight(1f).heightIn(min = 50.dp).clip(PILL).background(if (on) C.sun else Color.Transparent).clickable(role = Role.Tab, onClick = press).semantics { selected = on }, Arrangement.spacedBy(1.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Icon(icon, 19.dp, if (on) C.brand else C.onBrand); T(label, size = S.small * if (tight) .74f else .92f, w = 5, color = if (on) C.brand else C.onBrand, align = TextAlign.Center, lines = 1)
        }
        bar.forEach { x -> one(x.label, x.icon, x.key == at) { app.go(x.key) } }
        if (rest.isNotEmpty()) one(app.t("more"), "more", rest.any { it.key == at }, more)
    }
}
@Composable
private fun Side(tabs: List<Tab>, at: String, open: (Open) -> Unit) {
    // A phone on its side is not tall enough to keep the account in place, so there the whole menu moves.
    val low = LocalConfiguration.current.screenHeightDp < 600; val app = LocalApp.current; val move = rememberScrollState()
    Column(Modifier.width(256.dp).fillMaxHeight().background(C.brand).navigationBarsPadding().then(if (low) Modifier.verticalScroll(move) else Modifier).padding(horizontal = 20.dp, vertical = if (low) 12.dp else 20.dp), Arrangement.spacedBy(if (low) 10.dp else 20.dp)) {
    CompositionLocalProvider(LocalContentColor provides Color.White, LocalWall provides true) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Logo(); Column(Modifier.weight(1f)) { T(app.info?.s("hospital") ?: "", size = S.lead, w = 6, lines = 2); app.hat?.let { Small(hatName(it), lines = 1) } } }
        @Composable fun line(icon: String, label: String, on: Boolean = false, low: Boolean = false, a11y: String? = null, count: String = "", press: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = if (low) 42.dp else 48.dp).clip(PILL).background(if (on) C.sun else Color.Transparent).clickable(role = if (low) Role.Button else Role.Tab, onClick = press).semantics { if (!low) selected = on; a11y?.let { contentDescription = it } }.padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { val fore = if (on) C.brand else if (low) Color.White else C.onBrand; Icon(icon, 19.dp, fore); T(label, Modifier.weight(1f), 14.sp, 5, fore, lines = 1); if (count.isNotEmpty()) Tag(count, Tone.Warn) }
        Column(if (low) Modifier else Modifier.weight(1f).verticalScroll(move), Arrangement.spacedBy(2.dp)) {
            (if (tabs.size > 7) GROUPS.map { g -> g to tabs.filter { it.group == g } }.filter { it.second.isNotEmpty() } else listOf("" to tabs)).forEach { (name, list) ->
                if (name.isNotEmpty()) Small(name, Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp))
                list.forEach { x -> line(x.icon, x.label, x.key == at) { app.go(x.key) } }
            }
        }
        Column { Box(Modifier.fillMaxWidth().padding(bottom = 12.dp).height(1.dp).background(C.brandDark)); Small("Account and help", Modifier.padding(start = 16.dp, bottom = 4.dp))
            line("bell", app.t("notices"), low = true, count = unread()) { open(Open.Notices) }
            line("user", app.me?.s("name") ?: "", low = true, a11y = "Your account, ${app.me?.s("name")}") { open(Open.Menu) }
            line("lock", if (app.me?.yes("password") == true) "Change password" else "Set a password", low = true) { open(Open.Password) }
            if (app.hat != null) line("question", app.t("howItWorks"), low = true) { open(Open.Guide) } }
    } }
}
@Composable
private fun Account(close: () -> Unit, password: () -> Unit, guide: () -> Unit) {
    val app = LocalApp.current
    fun leave() { close(); app.launch { app.leave() } }
    Sheet(app.me?.s("name") ?: "", close) {
        if (app.hats.size > 1) Stack(8) { Small("Use the app as", w = 5); app.hats.forEach { h -> Btn(hatName(h), if (h.key == app.hat?.key) Look.Main else Look.Plain, full = true) { close(); app.wear(h) } } }
        Pick(app.t("language"), LANGS, app.lang) { app.changeLang(it) }
        if (app.hat?.isStaff == true) Small("Tasks and the journey are translated. Desk screens are in English.")
        Toggle(app.t("biggerText"), app.big) { app.changeBig(it) }
        if (app.hat != null) Btn(app.t("howItWorks"), Look.Plain, "question", full = true, press = guide)
        Btn(if (app.me?.yes("password") == true) "Change password" else "Set a password", Look.Plain, "lock", full = true, press = password)
        if (app.waiting.isNotEmpty()) Sure(app.t("signOut"), "Sign out and lose ${app.waiting.size} not sent", Look.Plain, "out", full = true) { leave() } else Btn(app.t("signOut"), Look.Plain, "out", full = true) { leave() }
        Small("SevaCare", color = C.ink3)
    }
}
