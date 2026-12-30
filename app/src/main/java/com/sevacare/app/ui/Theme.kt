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

/**
 * Dark green and lime, from the hospital's own drawings. A deep green head carries the one number that matters,
 * a white sheet lies under it, rows are warm white cards, and lime marks the one thing to press next.
 * The same colours as the website.
 */
object C {
    val brand = Color(0xFF073B3A); val brandDark = Color(0xFF114E4D); val onBrand = Color(0xFFB9DFDD)
    val sun = Color(0xFFC8F560); val floor = Color(0xFFFAF8F3); val deep = Color(0xFFF1EEE6)
    val ink = Color(0xFF141918); val ink2 = Color(0xFF5C6361); val ink3 = Color(0xFF656C6A)
    val hair = Color(0xFFE6E2D8); val edge = Color(0xFF8C9390); val coral = Color(0xFFFF7A59)
    val bad = Color(0xFF8E2A12); val badSoft = Color(0xFFFFEAE4); val good = brand; val goodSoft = Color(0xFFEFFBCE); val warn = Color(0xFF3D1206); val warnSoft = badSoft
}
class Sizes(big: Boolean) {
    val small = if (big) 16.sp else 13.sp; val body = if (big) 18.sp else 15.sp; val lead = if (big) 21.sp else 18.sp
    val title = if (big) 26.sp else 22.sp; val head = if (big) 37.sp else 32.sp; val huge = if (big) 57.sp else 52.sp
}
val LocalSizes = staticCompositionLocalOf { Sizes(false) }
val S: Sizes @Composable @ReadOnlyComposable get() = LocalSizes.current

private fun family(w4: Int, w5: Int, w6: Int) = FontFamily(Font(w4, FontWeight.Normal), Font(w5, FontWeight.Medium), Font(w6, FontWeight.SemiBold))
private val LATIN = FontFamily(Font(R.font.plus_jakarta_400, FontWeight.Normal), Font(R.font.plus_jakarta_600, FontWeight.SemiBold), Font(R.font.plus_jakarta_700, FontWeight.Bold), Font(R.font.plus_jakarta_800, FontWeight.ExtraBold))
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
    val base = style(sizes.body); val strong = style(sizes.title, FontWeight.ExtraBold)
    val type = Typography(displayLarge = strong, displayMedium = strong, displaySmall = strong, headlineLarge = strong, headlineMedium = strong, headlineSmall = strong, titleLarge = strong, titleMedium = style(sizes.lead, FontWeight.Bold), titleSmall = base, bodyLarge = base, bodyMedium = base, bodySmall = style(sizes.small), labelLarge = style(sizes.body, FontWeight.SemiBold), labelMedium = style(sizes.small, FontWeight.SemiBold), labelSmall = style(sizes.small))
    val colors = lightColorScheme(primary = C.brand, onPrimary = Color.White, primaryContainer = C.goodSoft, onPrimaryContainer = C.ink, secondary = C.brand, onSecondary = Color.White, secondaryContainer = C.goodSoft, onSecondaryContainer = C.ink, tertiary = C.brand, background = C.floor, onBackground = C.ink, surface = Color.White, onSurface = C.ink, surfaceVariant = C.floor, onSurfaceVariant = C.ink2, surfaceTint = Color.White, outline = C.edge, outlineVariant = C.hair, error = C.bad, onError = Color.White, errorContainer = C.badSoft, onErrorContainer = C.bad, surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = C.floor, scrim = C.ink)
    MaterialTheme(colorScheme = colors, typography = type) { CompositionLocalProvider(LocalSizes provides sizes, LocalContentColor provides C.ink, LocalTextStyle provides base, content = content) }
}
