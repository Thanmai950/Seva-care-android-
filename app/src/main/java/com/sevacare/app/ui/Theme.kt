package com.sevacare.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.R
import com.sevacare.app.core.Session

/**
 * Emerald and mint, from the owner's Stitch design. White cards lie on a pale ground, an emerald card holds the one
 * thing that matters now, coral marks the step being waited for, and dark red what is late, dangerous or unpaid.
 * The same colours as the website.
 */
object C {
    val brand = Color(0xFF0B4F4A); val brandDark = Color(0xFF003733); val onBrand = Color(0xFFA9D6CF)
    /** The bright mint that shows on emerald, the mint of buttons and icons, and the palest one. */
    val sun = Color(0xFFB2EEE7); val mint = Color(0xFFCDE8E1); val mintSoft = Color(0xFFD8F3EC)
    val canvas = Color(0xFFF7FAF9); val floor = Color(0xFFF1F4F3); val deep = Color(0xFFE4E9E7)
    val ink = Color(0xFF181C1C); val ink2 = Color(0xFF3F4947); val ink3 = Color(0xFF56605E)
    val hair = Color(0xFFE3E9E7); val edge = Color(0xFF8B9894); val line = Color(0xFFCDD6D3); val coral = Color(0xFFFF8A6B)
    val bad = Color(0xFF8B1900); val badSoft = Color(0xFFFFE9E4); val badTile = Color(0xFFFFDAD2); val owe = Color(0xFFFFF0EC); val good = brand; val goodSoft = mint; val warn = bad; val warnSoft = badSoft
}
class Sizes(big: Boolean) {
    val small = if (big) 15.sp else 12.5.sp; val body = if (big) 17.sp else 14.5.sp; val lead = if (big) 20.sp else 16.sp
    val title = if (big) 23.sp else 18.sp; val head = if (big) 31.sp else 25.sp; val huge = if (big) 48.sp else 38.sp
}
val LocalSizes = staticCompositionLocalOf { Sizes(false) }
val S: Sizes @Composable @ReadOnlyComposable get() = LocalSizes.current

private fun family(w4: Int, w5: Int, w6: Int) = FontFamily(Font(w4, FontWeight.Normal), Font(w5, FontWeight.Medium), Font(w6, FontWeight.SemiBold))
private val LATIN = FontFamily(Font(R.font.plus_jakarta_400, FontWeight.Normal), Font(R.font.plus_jakarta_600, FontWeight.SemiBold), Font(R.font.plus_jakarta_700, FontWeight.Bold), Font(R.font.plus_jakarta_800, FontWeight.ExtraBold))
private val FAMILY = mapOf("hi" to family(R.font.anek_devanagari_400, R.font.anek_devanagari_500, R.font.anek_devanagari_600), "kn" to family(R.font.anek_kannada_400, R.font.anek_kannada_500, R.font.anek_kannada_600), "te" to family(R.font.anek_telugu_400, R.font.anek_telugu_500, R.font.anek_telugu_600))

/**
 * Many phones are set to show things large, which leaves a page only about 360 dp wide and makes everything on it look
 * too big. There, sizes shrink a little together, so that a page always has about the same room. Larger text, chosen in
 * the account or in the phone's own settings, still makes the text larger.
 */
@Composable
fun FitPhone(big: Boolean, content: @Composable () -> Unit) {
    val wide = LocalConfiguration.current.screenWidthDp; val own = LocalContext.current.resources.displayMetrics.density
    val part = if (big || wide >= ROOM) 1f else (wide / ROOM).coerceAtLeast(.9f)
    CompositionLocalProvider(LocalDensity provides Density(own * part, LocalDensity.current.fontScale), content = content)
}
private const val ROOM = 392f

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
    val colors = lightColorScheme(primary = C.brand, onPrimary = Color.White, primaryContainer = C.goodSoft, onPrimaryContainer = C.ink, secondary = C.brand, onSecondary = Color.White, secondaryContainer = C.goodSoft, onSecondaryContainer = C.ink, tertiary = C.brand, background = C.canvas, onBackground = C.ink, surface = Color.White, onSurface = C.ink, surfaceVariant = C.floor, onSurfaceVariant = C.ink2, surfaceTint = Color.White, outline = C.edge, outlineVariant = C.hair, error = C.bad, onError = Color.White, errorContainer = C.badSoft, onErrorContainer = C.bad, surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = C.floor, scrim = C.ink)
    MaterialTheme(colorScheme = colors, typography = type) { CompositionLocalProvider(LocalSizes provides sizes, LocalContentColor provides C.ink, LocalTextStyle provides base) { FitPhone(app.big, content) } }
}
