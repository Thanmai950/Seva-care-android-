package com.sevacare.app.feature.shell

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*

/**
 * Keeps patients' records out of screenshots, screen recordings and the list of recent apps while staff are signed in.
 * A family may keep a picture of their own token or pass, so for them only the list of recent apps is covered. The sample hospital has nobody to protect.
 */
@Composable
fun Curtain(activity: Activity, app: Session) {
    val real = app.me != null && app.server != Session.SAMPLE; val staff = real && app.hats.any { it.isStaff }
    SideEffect {
        if (staff) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!real)
    }
}

private fun guard(context: Context) = context.getSystemService(KeyguardManager::class.java)
/** The phone's own question: fingerprint, face, PIN or pattern. The app never sees any of them. Null when the phone has no screen lock. */
@Suppress("DEPRECATION")
private fun question(context: Context, title: String): Intent? = guard(context)?.takeIf { it.isDeviceSecure }?.createConfirmDeviceCredentialIntent(title, "")
/** Runs what it is given once the owner of the phone has answered. */
@Composable
private fun owner(none: () -> Unit, done: () -> Unit): () -> Unit {
    val context = LocalContext.current; val title = LocalApp.current.t("locked"); val now by rememberUpdatedState(done)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { if (it.resultCode == Activity.RESULT_OK) now() }
    return { question(context, title)?.let { ask.launch(it) } ?: none() }
}

/** Shown in place of everything else until the owner of the phone unlocks it. */
@Composable
fun Locked() {
    // Without a screen lock there is nothing left to ask, and taking it off needed the same PIN.
    val app = LocalApp.current; val ask = owner({ app.changeLock(false) }) { app.unlock() }
    LaunchedEffect(Unit) { ask() }
    Column(Modifier.fillMaxSize().background(Color.White).padding(24.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Logo(72.dp); T(app.t("locked"), size = 22.sp, w = 7, align = TextAlign.Center, heading = true)
        Column(Modifier.widthIn(max = 360.dp), Arrangement.spacedBy(8.dp)) { Btn(app.t("unlock"), icon = "lock", full = true) { ask() }; Btn(app.t("signOut"), Look.Quiet, full = true) { app.launch { app.leave() } } }
    }
}
/** The switch in the account. Turning it on or off both need the owner of the phone. */
@Composable
fun LockSwitch() {
    val app = LocalApp.current; var none by remember { mutableStateOf(false) }; val flip = owner({ none = true; app.changeLock(false) }) { app.changeLock(!app.lockOn) }
    Toggle(app.t("appLock"), app.lockOn, app.t("appLockNote")) { none = false; flip() }; if (none) Notice(app.t("appLockNone"))
}

/** Every phone and computer where this account is open. One that is not yours can be signed out from here. */
@Composable
fun Devices() {
    val app = LocalApp.current; val got = load("me.devices"); val d = doer(); val list = got.rows
    fun out(id: String?) = d.run("me.signOut", some("id" to id), app.t("signedOutDone"))
    Muted(app.t("devicesNote")); if (got.data == null) Loading(got.error)
    if (list.isNotEmpty()) Rows(list) { x -> val name = x["device"] ?: app.t("someDevice"); Item { Tile("lock"); Grow { T(name, w = 6); Small(if (x.yes("here")) app.t("thisDevice") else app.t("lastUsed", "x" to dayTime(x.n("seen")))) }; if (!x.yes("here")) Btn(app.t("signOut"), Look.Quiet, a11y = "${app.t("signOut")}, $name", busy = d.busy != null) { out(x.id) } } }
    Problem(d); if (list.size > 1) Btn(app.t("signOutOthers"), Look.Danger, "out", d.busy != null, full = true) { out(null) }
}
