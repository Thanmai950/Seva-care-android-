package com.sevacare.app.feature.welcome

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

private class Door(val x: Float, val label: String, val color: Color, val line: String, val width: Float)
private val DOORS = listOf(Door(40f, "Doctor", Color(0xFF5E93F2), "M206 620V340L190 324H106L90 308V216", 12f), Door(190f, "Lab", Color(0xFFB48AF0), "M240 620V216", 12f), Door(340f, "Pharmacy", Color(0xFF3FC27C), "M274 620V320L290 304H374L390 288V216", 12f), Door(490f, "Way home", C.line, "M314 620V420L334 400H520L540 380V216", 20f))

/** The hospital corridor: painted lines leave the entrance together and turn off at each door. */
@Composable
fun Corridor(modifier: Modifier = Modifier) {
    val pen = rememberTextMeasurer(); val face = LocalTextStyle.current; val lines = remember { DOORS.map { PathParser().parsePathString(it.line).toPath() } }
    Canvas(modifier.fillMaxWidth().aspectRatio(620f / 470f).clipToBounds().semantics { contentDescription = "A hospital corridor. Painted floor lines lead to the doctor, the lab, the pharmacy and the way home" }) {
        val k = size.width / 620f
        scale(k, k, Offset.Zero) {
            fun box(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float = 0f) = drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r))
            box(0f, 0f, 620f, 216f, C.plumLight); box(0f, 216f, 620f, 404f, Color(0xFF5B3153)); box(0f, 206f, 620f, 10f, Color(0xFF2A0F25))
            DOORS.forEachIndexed { i, d ->
                box(d.x + 5, 16f, 90f, 26f, Color.White, 4f); box(d.x, 54f, 100f, 162f, Color(0xFF2A0F25)); val home = i == DOORS.lastIndex; box(d.x + 6, 60f, 88f, 156f, if (home) Color(0xFFFFE9A8) else Color(0xFFEADFE7))
                if (home) { drawCircle(C.line, 16f, Offset(d.x + 66, 104f)); drawPath(PathParser().parsePathString("M${d.x + 6} 176L${d.x + 40} 140L${d.x + 62} 162L${d.x + 94} 132V216H${d.x + 6}Z").toPath(), Color(0xFF7CB08A)) }
                else { box(d.x + 32, 76f, 36f, 46f, Color(0xFFB9A3B3), 4f); box(d.x + 80, 136f, 6f, 26f, C.plum, 3f) }
            }
            DOORS.forEachIndexed { i, d -> drawPath(lines[i], d.color, style = Stroke(d.width, join = StrokeJoin.Round)) }
        }
        // The signs are part of the drawing, so they grow with it and not with the phone's text size.
        DOORS.forEach { d -> val t = pen.measure(d.label, TextStyle(fontFamily = face.fontFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.ink), density = Density(k)); drawText(t, topLeft = Offset((d.x + 50) * k - t.size.width / 2, 29 * k - t.size.height / 2)) }
    }
}
