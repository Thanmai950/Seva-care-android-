package com.sevacare.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.LocalApp
import kotlinx.serialization.json.*

private class Shape(val path: Path, val fill: Color?, val stroke: Color?, val width: Float)
/** Drawn portraits of the sample hospital's invented people. A build for a real hospital does not hold the file. */
private object Faces {
    private var all: JsonObject? = null; private val made = HashMap<String, List<Shape>?>()
    /** Written as #RRGGBB, or #RRGGBBAA where something shows through. */
    private fun color(x: String?): Color? { if (x == null || !x.startsWith("#")) return null; val n = x.drop(1).toLong(16); return if (x.length == 9) Color(((n and 0xFF) shl 24) or (n shr 8)) else Color(0xFF000000 or n) }
    fun of(name: String, read: () -> String): List<Shape>? = made.getOrPut(name) {
        val file = all ?: (runCatching { Json.parseToJsonElement(read()).jsonObject }.getOrNull() ?: JsonObject(emptyMap())).also { all = it }
        file[name]?.jsonArray?.map { it.jsonArray.map { x -> x.jsonPrimitive.content } }?.map { x -> Shape(PathParser().parsePathString(x[0]).toPath(), color(x[1]), color(x.getOrNull(2)), x.getOrNull(3)?.toFloat() ?: 0f) }
    }
}
private val TINTS = listOf(0xFFDCE8FF, 0xFFDDF3E8, 0xFFFFE7CF, 0xFFECE4FF, 0xFFFFE0E8, 0xFFD8F1F5).map { Color(it) }
/** A calm background for a name. The same name always gets the same one, here and on the website. */
fun tintOf(name: String) = TINTS[(name.fold(7L) { n, c -> (n * 31 + c.code) and 0xFFFFFFFF } % TINTS.size).toInt()]
fun initials(name: String) = name.replace(Regex("^Dr\\.? "), "").split(Regex("\\s+")).take(2).joinToString("") { it.take(1) }.uppercase()

/** Someone's portrait, or their initials. `bust` shows the shoulders as well, and has no round background. */
@Composable
fun Face(name: String, size: Dp = 46.dp, bust: Boolean = false) {
    val context = LocalContext.current; val sample = LocalApp.current.info?.yes("demo") == true
    val shapes = remember(name, sample) { if (sample) Faces.of(name) { context.assets.open("faces.json").bufferedReader().readText() } else null }
    val box = Modifier.size(size).clearAndSetSemantics {}
    if (shapes == null) Box(box.background(tintOf(name), CircleShape), Alignment.Center) { T(initials(name), size = (size.value * .36f).sp, w = 6, color = C.ink) }
    else Canvas(if (bust) box else box.clip(CircleShape).background(tintOf(name))) {
        // The head and collar for a small circle, or everything down to the shoulders.
        val w = if (bust) 220f else 150f; val k = this.size.height / w
        withTransform({ translate((this@Canvas.size.width - (if (bust) 200f else 140f) * k) / 2 - (if (bust) 0f else 30f * k), if (bust) 0f else -8f * k); scale(k, k, Offset.Zero) }) {
            shapes.forEach { s -> s.fill?.let { drawPath(s.path, it) }; s.stroke?.let { drawPath(s.path, it, style = Stroke(s.width, cap = StrokeCap.Round)) } }
        }
    }
}
