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
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.CircleShape
import com.sevacare.app.core.LocalPush

/** How much news is unread, in as few letters as possible. */
@Composable fun unread(): String { val n = load("notices.list").row?.n("unread") ?: 0; return if (n > 9) "9+" else if (n > 0) "$n" else "" }
/** The bell. The same news also arrives as a notification on phones where it is switched on. */
@Composable
fun Bell(open: () -> Unit) {
    val app = LocalApp.current; val count = unread()
    Box { IconBtn("bell", app.t("notices") + if (count.isNotEmpty()) ", $count" else "", press = open); if (count.isNotEmpty()) Box(Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 1.dp).background(C.coral, CircleShape).padding(horizontal = 6.dp).clearAndSetSemantics {}) { Small(count, color = C.ink, w = 6) } }
}
@Composable
fun Notices(close: () -> Unit) {
    val app = LocalApp.current; val push = LocalPush.current; val got = load("notices.list"); val d = doer(); var busy by remember { mutableStateOf(false) }
    fun enable() { busy = true; app.launch { push.enable(); busy = false } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { enable() }
    LaunchedEffect(Unit) { push.check() }
    Sheet(app.t("notices"), close) {
        if (push.on == false) Panel { T(app.t("notifyHint")); Btn(app.t("notifyOn"), Look.Line, "bell", busy) { if (!push.allowed && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else enable() } }
        push.error?.let { Notice(it) }
        Show(got) { x -> val list = x.rows("list"); if (list.isEmpty()) Empty(app.t("noNotices"), "bell") else Rows(list) { n -> val read = n.yes("read")
            Item({ close(); if (!read) d.run("notices.read", obj("id" to n.id)); openNotice(app, n.s("path"), n["patientId"]) }) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (read) Color.Transparent else C.brand).semantics { if (!read) contentDescription = "Unread" })
                Grow { T(n.s("title"), w = if (read) 4 else 6); n["body"]?.let { Small(it) } }; Small(whenShort(n.n("at")))
            } }
        }
    }
}
/** News about a patient opens as that patient's family, even when the person is also staff here. */
fun openNotice(app: Session, path: String, patientId: String?) {
    val h = app.hats.find { if (patientId != null) it.patientId == patientId else it.isStaff }
    if (h != null && h.key != app.hat?.key) app.wear(h)
    app.go(path.substringBefore('/'), path.substringAfter('/', "").ifEmpty { null })
}
