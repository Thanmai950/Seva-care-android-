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
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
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
    "orders" -> Orders(); "stock" -> Stock(); "blood" -> BloodBank(); "today" -> Overview(); "reports" -> Reports(); "votes" -> Votes()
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
    val screen = @Composable { Column(Modifier.fillMaxSize()) { Connection(); FirstTime { open = Open.Guide }; Box(Modifier.weight(1f)) { key(app.hat?.key) { kept.SaveableStateProvider("${at.key}/${at.id}") { Screen(at) } } } } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val full = maxWidth
        if (wide) Row {
            Side(tabs, at.key) { open = it }
            CompositionLocalProvider(LocalRoom provides full - 240.dp) { Box(Modifier.weight(1f)) { screen() } }
        } else Column {
            Row(Modifier.fillMaxWidth().background(C.brand).padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(CARD).clickable(role = Role.Button) { open = Open.Menu }.clearAndSetSemantics { contentDescription = "Your account, ${app.me?.s("name")}"; role = Role.Button; onClick { open = Open.Menu; true } }.padding(horizontal = 8.dp, vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Face(app.me?.s("name") ?: "", 44.dp); Column { T(app.me?.s("name") ?: "", size = S.lead, w = 6, color = Color.White, lines = 1); Small(join(app.hat?.let(::hatName), app.info?.get("hospital")), color = C.onBrand, lines = 1) }
                }
                Bell { open = Open.Notices } }
            CompositionLocalProvider(LocalRoom provides full) { Box(Modifier.weight(1f)) { screen() } }
            if (tabs.size > 1) Bar(tabs, at.key) { open = Open.More }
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
@Composable
private fun Bar(tabs: List<Tab>, at: String, more: () -> Unit) = Column(Modifier.shadow(12.dp, RectangleShape, false, Color(0x4D1640A0), Color(0x4D1640A0)).background(Color.White)) {
    val app = LocalApp.current; val bar = if (tabs.size > 5) tabs.take(4) else tabs; val rest = tabs.drop(bar.size)
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 4.dp)) {
        @Composable fun one(label: String, icon: String, on: Boolean, press: () -> Unit) = Column(Modifier.weight(1f).heightIn(min = 66.dp).clip(CARD).clickable(role = Role.Tab, onClick = press).semantics { selected = on }, Arrangement.spacedBy(3.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Box(Modifier.background(if (on) C.brand else Color.Transparent, CARD).padding(horizontal = 16.dp, vertical = 4.dp)) { Icon(icon, color = if (on) Color.White else C.ink2) }
            T(label, size = S.small * .92f, w = if (on) 8 else 5, color = if (on) C.brandDark else C.ink2, align = TextAlign.Center, lines = 1)
        }
        bar.forEach { x -> one(x.label, x.icon, x.key == at) { app.go(x.key) } }
        if (rest.isNotEmpty()) one(app.t("more"), "more", rest.any { it.key == at }, more)
    }
}
@Composable
private fun Side(tabs: List<Tab>, at: String, open: (Open) -> Unit) = Column(Modifier.width(240.dp).fillMaxHeight().background(C.brand).navigationBarsPadding().padding(12.dp), Arrangement.spacedBy(16.dp)) {
    val app = LocalApp.current
    Row(Modifier.padding(start = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Logo(40.dp); T(app.info?.s("hospital") ?: "", Modifier.weight(1f), S.lead, 6, Color.White, lines = 2); Bell { open(Open.Notices) } }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp)) {
        (if (tabs.size > 7) GROUPS.map { g -> g to tabs.filter { it.group == g } }.filter { it.second.isNotEmpty() } else listOf("" to tabs)).forEach { (name, list) ->
            if (name.isNotEmpty()) Small(name, Modifier.padding(start = 12.dp, top = 12.dp), C.onBrand)
            list.forEach { x -> val on = x.key == at; Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CONTROL).background(if (on) Color.White else Color.Transparent).clickable(role = Role.Tab) { app.go(x.key) }.semantics { selected = on }.padding(horizontal = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Icon(x.icon, color = if (on) C.brand else C.onBrand); T(x.label, w = if (on) 6 else 5, color = if (on) C.brandDark else Color.White) } }
        }
    }
    Row(Modifier.fillMaxWidth().clip(CARD).background(C.brandDark).clickable(role = Role.Button) { open(Open.Menu) }.padding(10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Face(app.me?.s("name") ?: "", 42.dp); Column(Modifier.weight(1f)) { T(app.me?.s("name") ?: "", w = 5, color = Color.White, lines = 1); app.hat?.let { Small(hatName(it), color = C.onBrand, lines = 1) } }; Icon("menu", 18.dp, Color.White) }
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
        if (app.hat != null) Btn(app.t("howItWorks"), Look.Plain, "help", full = true, press = guide)
        Btn(if (app.me?.yes("password") == true) "Change password" else "Set a password", Look.Plain, "lock", full = true, press = password)
        if (app.waiting.isNotEmpty()) Sure(app.t("signOut"), "Sign out and lose ${app.waiting.size} not sent", Look.Plain, "out", full = true) { leave() } else Btn(app.t("signOut"), Look.Plain, "out", full = true) { leave() }
        Small("SevaCare", color = C.ink3)
    }
}
