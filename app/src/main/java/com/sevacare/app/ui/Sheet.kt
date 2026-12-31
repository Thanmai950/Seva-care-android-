package com.sevacare.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sevacare.app.core.*

/** A panel for one job. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(heading: String, close: () -> Unit, wide: Boolean = false, content: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), sheetMaxWidth = if (wide) 1000.dp else 560.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), containerColor = Color.White, contentColor = C.ink, dragHandle = null) {
        val app = LocalApp.current
        FitPhone(app.big) { CompositionLocalProvider(LocalRoom provides (minOf(LocalConfiguration.current.screenWidthDp, if (wide) 1000 else 560) - 40).dp, LocalFirst provides false, LocalOnCard provides true, LocalWall provides false, LocalPale provides false, LocalContentColor provides C.ink) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) { T(heading, Modifier.weight(1f), S.lead, 6, heading = true); IconBtn("close", "Close", press = close) }
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp), content = content)
        } }
    }

/** Shows a paper as it will print. Android's print window can also save it as a PDF. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Printer(title: String, html: String) {
    val context = LocalContext.current
    // The server escapes every value it puts on a page, and no script or network is allowed in it.
    val page = remember(html) { WebView(context).apply { settings.javaScriptEnabled = false; settings.blockNetworkLoads = true; settings.allowFileAccess = false; settings.builtInZoomControls = true; settings.displayZoomControls = false; settings.useWideViewPort = true; settings.loadWithOverviewMode = true; loadDataWithBaseURL(null, html, "text/html", "utf-8", null) } }
    DisposableEffect(page) { onDispose { page.destroy() } }
    AndroidView({ page }, Modifier.fillMaxWidth().height(440.dp).clip(CONTROL).border(1.dp, C.hair, CONTROL))
    Btn("Print or save as PDF", icon = "print", full = true) { (context.getSystemService(Context.PRINT_SERVICE) as PrintManager).print(title, page.createPrintDocumentAdapter(title), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()) }
}
/** The bill, the prescription or discharge summary, or the test reports of one visit. */
@Composable
fun PaperButton(visitId: String, kind: String, label: String, look: Look = Look.Plain, a11y: String? = null) {
    var open by remember { mutableStateOf(false) }
    Btn(label, look, "print", a11y = a11y) { open = true }
    if (open) Sheet(label, { open = false }) { Show(load("paper.page", obj("visitId" to visitId, "kind" to kind))) { Printer(it.s("title"), it.s("html")) } }
}
