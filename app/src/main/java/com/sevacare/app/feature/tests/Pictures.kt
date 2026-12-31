package com.sevacare.app.feature.tests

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
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.LocalContentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pictures already fetched, so opening one again costs nothing. They are never saved on the phone. */
private val SEEN = object : LinkedHashMap<String, ImageBitmap>(16, .75f, true) { override fun removeEldestEntry(eldest: Map.Entry<String, ImageBitmap>) = size > 12 }
private sealed interface Shot { data object Wait : Shot; data object Bad : Shot; class Ready(val image: ImageBitmap) : Shot }
@Composable
private fun shot(id: String): Shot { val app = LocalApp.current
    val got by produceState<Shot>(SEEN[id]?.let { Shot.Ready(it) } ?: Shot.Wait, id) {
        SEEN[id]?.let { value = Shot.Ready(it); return@produceState }
        value = try { val data = app.call("picture.get", obj("id" to id)).row()?.s("data") ?: ""; withContext(Dispatchers.Default) { picture(data)?.asImageBitmap() }?.let { SEEN[id] = it; Shot.Ready(it) } ?: Shot.Bad } catch (_: ApiError) { Shot.Bad }
    }
    return got
}
private val FILM = Color(0xFF050908)
/** Pictures of a scan. Each one opens large. */
@Composable
fun Pictures(list: List<Row>, name: String, remove: ((String) -> Unit)? = null) { var open by remember { mutableStateOf<Int?>(null) }
    val n = if (LocalRoom.current >= 760.dp) 3 else if (LocalRoom.current >= 480.dp) 2 else 1
    Stack(12) { list.withIndex().chunked(n).forEach { line -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { line.forEach { (i, p) -> Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(4 / 3f).clip(CARD).background(FILM).clickable(role = Role.Button) { open = i }.semantics { contentDescription = "${p["note"] ?: name}, open picture ${i + 1}" }, Alignment.Center) { when (val s = shot(p.id)) { is Shot.Ready -> Image(s.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit); Shot.Wait -> Spin(color = Color.White); Shot.Bad -> Icon("alert", color = Color.White) } }
        p["note"]?.let { Small(it) }; remove?.let { Sure("Remove", "Yes, remove it", Look.Quiet, a11y = "Remove picture ${i + 1}") { it(p.id) } }
    } }; repeat(n - line.size) { Spacer(Modifier.weight(1f)) } } } }
    open?.let { Viewer(list, it, name) { open = null } }
}
/** One picture on black, as large as the screen allows. Pinch or press + to look closer, then drag. */
@Composable
private fun Viewer(list: List<Row>, start: Int, name: String, close: () -> Unit) = Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
    var at by remember { mutableIntStateOf(start) }; var zoom by remember(at) { mutableFloatStateOf(1f) }; var x by remember(at) { mutableFloatStateOf(0f) }; var y by remember(at) { mutableFloatStateOf(0f) }; val p = list[at.coerceAtMost(list.size - 1)]
    val hands = rememberTransformableState { k, pan, _ -> zoom = (zoom * k).coerceIn(1f, 6f); if (zoom > 1f) { x += pan.x; y += pan.y } else { x = 0f; y = 0f } }
    CompositionLocalProvider(LocalContentColor provides Color.White, LocalWall provides true) { Column(Modifier.fillMaxSize().background(FILM).systemBarsPadding().padding(8.dp)) {
        Across(gap = 4) { T(name, Modifier.weight(1f).padding(start = 8.dp), w = 6, lines = 1); if (list.size > 1) Small("${at + 1} / ${list.size}")
            Round("−", "Smaller", zoom > 1f) { zoom = (zoom - 1).coerceAtLeast(1f); if (zoom == 1f) { x = 0f; y = 0f } }; Round("+", "Larger", zoom < 6f) { zoom = (zoom + 1).coerceAtMost(6f) }; IconBtn("close", "Close picture", press = close) }
        Box(Modifier.weight(1f).fillMaxWidth().clip(CARD).transformable(hands), Alignment.Center) { when (val s = shot(p.id)) { is Shot.Ready -> Image(s.image, p["note"] ?: name, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = x; translationY = y }, contentScale = ContentScale.Fit); Shot.Wait -> Spin(color = Color.White); Shot.Bad -> T("This picture could not be shown") } }
        Across { if (list.size > 1) IconBtn("back", "Previous picture") { at = (at + list.size - 1) % list.size }; T(p["note"] ?: "", Modifier.weight(1f), align = TextAlign.Center); if (list.size > 1) IconBtn("right", "Next picture") { at = (at + 1) % list.size } }
    } }
}
@Composable private fun Round(sign: String, label: String, on: Boolean, press: () -> Unit) = Box(Modifier.size(48.dp).clip(PILL).clickable(on, role = Role.Button, onClick = press).semantics { contentDescription = label }, Alignment.Center) { T(sign, Modifier.clearAndSetSemantics {}, S.title, 6, if (on) Color.White else C.edge) }
