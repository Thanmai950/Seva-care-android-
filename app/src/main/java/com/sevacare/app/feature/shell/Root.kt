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
import androidx.compose.foundation.shape.CircleShape
import com.sevacare.app.BuildConfig
import com.sevacare.app.feature.welcome.Welcome

@Composable
fun Root() {
    val app = LocalApp.current
    RunClock()
    SevaTheme(app) {
        Column(Modifier.fillMaxSize().background(Color.White)) {
            Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(C.brand))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !app.ready -> Box(Modifier.fillMaxSize().background(C.brand), Alignment.Center) { Logo(72.dp) }
                    app.server.isEmpty() -> CompositionLocalProvider(LocalTop provides if (wideScreen) null else ({ Spacer(Modifier.height(20.dp)) })) { ChooseHospital() }
                    app.me == null -> Welcome()
                    else -> Shell()
                }
                app.toast?.let { Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(start = 16.dp, end = 16.dp, bottom = 96.dp).clip(PILL).background(C.ink).padding(horizontal = 16.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }) { T(it, color = Color.White) } }
            }
        }
    }
}

/** For an app that is not made for one hospital: the person types the address their hospital gave them. */
@Composable
private fun ChooseHospital() {
    val app = LocalApp.current; var address by typing(); var error by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }
    fun go(to: String) { busy = true; error = null; app.launch { error = app.choose(to); busy = false } }
    Page(narrow = true, top = { Beside(12) { Logo(); T("SevaCare", size = S.title, w = 8) }; T("Which hospital?", Modifier.padding(top = 24.dp), S.head, heading = true); Muted("Ask the front desk for your hospital’s web address. It is the same as its website.") }) { Card { Field("Hospital’s web address", address, { address = it; error = null }, "For example care.yourhospital.in", Keys.Address)
        error?.let { Notice(it) }
        Btn("Continue", on = address.isNotBlank() && !busy, busy = busy, full = true) { go(address) } }
        if (BuildConfig.SAMPLE) Card { Tile("family"); Lead("Just looking?"); Muted("Try every role at a sample hospital inside this app. Its people and prices are invented, and it starts fresh each time."); Btn("Try the sample hospital", Look.Line, on = !busy) { go(Session.SAMPLE) } }
    }
}
