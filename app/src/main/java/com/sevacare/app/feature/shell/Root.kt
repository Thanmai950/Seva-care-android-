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
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sevacare.app.BuildConfig
import com.sevacare.app.feature.welcome.Welcome

@Composable
fun Root() {
    val app = LocalApp.current
    RunClock()
    SevaTheme(app) {
        // The clock and battery lie on white inside the app and on emerald at the sign-in.
        val light = app.ready && app.me != null; val view = LocalView.current
        (view.context as? android.app.Activity)?.let { SideEffect { WindowCompat.getInsetsController(it.window, view).isAppearanceLightStatusBars = light } }
        (view.context as? android.app.Activity)?.let { Curtain(it, app) }
        Column(Modifier.fillMaxSize().background(Color.White)) {
            Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(if (light) Color.White else C.brand))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !app.ready -> Box(Modifier.fillMaxSize().background(C.brand), Alignment.Center) { OnWall { Logo(72.dp) } }
                    app.server.isEmpty() -> ChooseHospital()
                    app.me == null -> Welcome()
                    app.locked -> Locked()
                    // Another person gets a new screen, even when the change takes less than one frame.
                    else -> key(app.token) { Shell() }
                }
                app.toast?.let { Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(start = 16.dp, end = 16.dp, bottom = 76.dp).clip(PILL).background(C.ink).padding(horizontal = 16.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }) { T(it, color = Color.White) } }
            }
        }
    }
}

/** Reached from the sign-in page, by someone whose hospital has its own address. */
@Composable
private fun ChooseHospital() {
    val app = LocalApp.current; var address by typing(); var error by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }
    fun go(to: String) { busy = true; error = null; app.launch { error = app.choose(to); busy = false } }
    val back: (() -> Unit)? = if (BuildConfig.SAMPLE) ({ go(Session.SAMPLE) }) else null; back?.let { androidx.activity.compose.BackHandler(onBack = it) }
    Page("Your hospital", back, true, sub = "Ask the front desk for your hospital’s web address. It is the same as its website.", deep = true) { Card { Field("Hospital’s web address", address, { address = it; error = null }, "For example care.yourhospital.in", Keys.Address)
        error?.let { Notice(it) }
        Btn("Continue", on = address.isNotBlank() && !busy, busy = busy, full = true) { go(address) } }
    }
}
