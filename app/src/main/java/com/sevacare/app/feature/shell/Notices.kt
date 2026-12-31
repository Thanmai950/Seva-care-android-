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
    Box { IconBtn("bell", app.t("notices") + if (count.isNotEmpty()) ", $count" else "", C.ink, Modifier.background(C.floor, CircleShape), press = open); if (count.isNotEmpty()) Box(Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 1.dp).background(C.bad, CircleShape).padding(horizontal = 6.dp).clearAndSetSemantics {}) { Small(count, color = Color.White, w = 6) } }
}
@Composable
fun Notices(close: () -> Unit) {
    val app = LocalApp.current; val push = LocalPush.current; val got = load("notices.list"); val d = doer(); var busy by remember { mutableStateOf(false) }; var kind by remember { mutableStateOf("all") }
    fun enable() { busy = true; app.launch { push.enable(); busy = false } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { enable() }
    LaunchedEffect(Unit) { push.check() }
    Sheet(app.t("notices"), close) {
        if (push.on == false) Panel { T(app.t("notifyHint")); Btn(app.t("notifyOn"), Look.Line, "bell", busy) { if (!push.allowed && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else enable() } }
        push.error?.let { Notice(it) }
        Show(got) { x -> val family = app.hat?.isStaff == false; val all = x.rows("list"); val list = all.filter { !family || kind == "all" || about(it) == kind }
            if (all.isNotEmpty() && family) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { listOf("all" to "everyone", "home" to "n_visits", "care" to "myReports", "bill" to "bill").forEach { (k, word) -> Chip(app.t(word), kind == k, true, Role.RadioButton) { kind = k } } }
            if (x.n("unread") > 0) Btn(app.t("readAll"), Look.Quiet, "check", d.busy != null) { d.run("notices.read", obj()) }
            if (list.isEmpty()) Empty(app.t("noNotices"), "bell")
            list.groupBy { isoDay(it.n("at")) == today() }.toSortedMap(reverseOrder()).forEach { (now, some) -> Stack(8) { Small(app.t(if (now) "dayToday" else "earlier"), w = 5); Rows(some) { n -> val read = n.yes("read")
                Box(Modifier.background(if (read) Color.Transparent else C.mintSoft)) { Item({ close(); if (!read) d.run("notices.read", obj("id" to n.id)); openNotice(app, n.s("path"), n["patientId"]) }) {
                    Tile(iconOf(n), red = n.yes("urgent")); Grow { T(n.s("title"), w = 6); n["body"]?.let { Small(it) } }; Small(whenShort(n.n("at"))); if (!read) Box(Modifier.size(9.dp).background(C.bad, CircleShape).semantics { contentDescription = "Unread" })
                } } } } }
        }
    }
}
private fun about(n: Row) = n.s("path").trimStart('/').let { if (it.startsWith("care") || it.startsWith("life")) "care" else if (it.startsWith("bill") || it.startsWith("claim")) "bill" else "home" }
private fun iconOf(n: Row) = n.s("path").trimStart('/').substringBefore('/').let { when { it in listOf("care", "life", "results", "orders", "samples") -> "file"; it in listOf("bill", "bills", "salaries", "spending") -> "bill"; it == "claims" -> "shield"; it in listOf("tasks", "help") -> "tasks"; it == "home" -> "calendar"; it in listOf("emergency", "ambulance", "trips") -> "ambulance"; else -> "bell" } }
/** News about a patient opens as that patient's family, even when the person is also staff here. */
fun openNotice(app: Session, path: String, patientId: String?) {
    val h = app.hats.find { if (patientId != null) it.patientId == patientId else it.isStaff }
    if (h != null && h.key != app.hat?.key) app.wear(h)
    app.go(path.substringBefore('/'), path.substringAfter('/', "").ifEmpty { null })
}
