package com.sevacare.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.R
import com.sevacare.app.core.Session

/** Plum walls, white floors and one yellow line that always means the way forward. The same colours as the website. */
object C {
    val plum = Color(0xFF35152F); val plumLight = Color(0xFF4C2444); val plumSoft = Color(0xFFD9C6D4)
    val line = Color(0xFFFFC61A); val floor = Color(0xFFF3F0F2)
    val ink = Color(0xFF231720); val ink2 = Color(0xFF5C4D58); val ink3 = Color(0xFF74656F)
    val hair = Color(0xFFE2DBE0); val edge = Color(0xFF8E7F89); val soft = Color(0xFFA8979F)
    val bad = Color(0xFFB3261E); val badSoft = Color(0xFFFCEBE9); val good = Color(0xFF1C7A47); val goodSoft = Color(0xFFE6F4EC); val warn = Color(0xFF8A5300); val warnSoft = Color(0xFFFFF3D1)
    val focus = Color(0xFF1F5FD1); val insurer = Color(0xFFDE5A12)
    /** Every department has its own colour, on dots and on the journey line. */
    fun of(who: String?) = when (who) {
        "doctor" -> Color(0xFF1F5FD1); "nurse" -> Color(0xFFD13B77); "lab" -> Color(0xFF7A45C2); "pharmacy" -> Color(0xFF138A4B); "billing" -> Color(0xFFA86A00)
        "insurance", "insurer" -> insurer; "support" -> Color(0xFF0C8A93); "family" -> line; else -> plum
    }
}
class Sizes(big: Boolean) {
    val small = if (big) 17.sp else 14.sp; val body = if (big) 19.sp else 16.sp; val lead = if (big) 22.sp else 19.sp
    val title = if (big) 27.sp else 24.sp; val head = if (big) 37.sp else 34.sp; val huge = if (big) 57.sp else 52.sp
}
val LocalSizes = staticCompositionLocalOf { Sizes(false) }
val S: Sizes @Composable @ReadOnlyComposable get() = LocalSizes.current

private fun family(w4: Int, w5: Int, w6: Int) = FontFamily(Font(w4, FontWeight.Normal), Font(w5, FontWeight.Medium), Font(w6, FontWeight.SemiBold))
private val LATIN = family(R.font.anek_latin_400, R.font.anek_latin_500, R.font.anek_latin_600)
private val FAMILY = mapOf("hi" to family(R.font.anek_devanagari_400, R.font.anek_devanagari_500, R.font.anek_devanagari_600), "kn" to family(R.font.anek_kannada_400, R.font.anek_kannada_500, R.font.anek_kannada_600), "te" to family(R.font.anek_telugu_400, R.font.anek_telugu_500, R.font.anek_telugu_600))

/** How wide the space for a screen is. Screens put things side by side when there is room. */
val LocalRoom = compositionLocalOf { 360.dp }
val roomy: Boolean @Composable get() = LocalRoom.current >= 760.dp
/** A tablet or a phone held sideways: the menu moves to the side. */
val wideScreen: Boolean @Composable get() = LocalConfiguration.current.screenWidthDp >= 840

@Composable
fun SevaTheme(app: Session, content: @Composable () -> Unit) {
    val sizes = remember(app.big) { Sizes(app.big) }; val face = FAMILY[app.lang] ?: LATIN
    fun style(s: TextUnit, w: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = face, fontSize = s, fontWeight = w, lineHeight = s * 1.4f)
    val base = style(sizes.body); val strong = style(sizes.title, FontWeight.SemiBold)
    val type = Typography(displayLarge = strong, displayMedium = strong, displaySmall = strong, headlineLarge = strong, headlineMedium = strong, headlineSmall = strong, titleLarge = strong, titleMedium = style(sizes.lead, FontWeight.SemiBold), titleSmall = base, bodyLarge = base, bodyMedium = base, bodySmall = style(sizes.small), labelLarge = style(sizes.body, FontWeight.Medium), labelMedium = style(sizes.small, FontWeight.Medium), labelSmall = style(sizes.small))
    val colors = lightColorScheme(primary = C.plum, onPrimary = Color.White, primaryContainer = C.floor, onPrimaryContainer = C.ink, secondary = C.plum, onSecondary = Color.White, secondaryContainer = C.floor, onSecondaryContainer = C.ink, tertiary = C.plum, background = Color.White, onBackground = C.ink, surface = Color.White, onSurface = C.ink, surfaceVariant = C.floor, onSurfaceVariant = C.ink2, surfaceTint = Color.White, outline = C.edge, outlineVariant = C.hair, error = C.bad, onError = Color.White, errorContainer = C.badSoft, onErrorContainer = C.bad, surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = C.floor, scrim = C.ink)
    MaterialTheme(colorScheme = colors, typography = type) { CompositionLocalProvider(LocalSizes provides sizes, LocalContentColor provides C.ink, LocalTextStyle provides base, content = content) }
}
