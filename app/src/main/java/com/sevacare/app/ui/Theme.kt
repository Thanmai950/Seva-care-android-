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
 * Clear blue: a calm blue wall, white cards on a pale floor, and one colour with an icon for each department.
 * Amber marks the one next step. The same colours as the website.
 */
object C {
    val brand = Color(0xFF1657E8); val brandDark = Color(0xFF0F45C2); val night = Color(0xFF0B2F8A); val onBrand = Color(0xFFDCE7FF); val sky = Color(0xFFEAF1FF)
    val sun = Color(0xFFFFB627); val floor = Color(0xFFF4F7FE); val rail = Color(0xFFC9D9FB)
    val ink = Color(0xFF10214B); val ink2 = Color(0xFF4F5D82); val ink3 = Color(0xFF5F6C90)
    val hair = Color(0xFFDCE5F6); val edge = Color(0xFF7F8DB1); val soft = Color(0xFFA9B6D3)
    val bad = Color(0xFFB3261E); val badSoft = Color(0xFFFDE8E6); val good = Color(0xFF0B6B4A); val goodSoft = Color(0xFFE0F5EC); val warn = Color(0xFF834700); val warnSoft = Color(0xFFFFF1DC)
    val focus = Color(0xFFFF7A00); val insurer = Color(0xFFD85A06)
    /** Colours for the icons of services. They are the departments' colours. */
    val pink = Color(0xFFD0306A); val violet = Color(0xFF7A4DE8); val green = Color(0xFF0B8457); val gold = Color(0xFFA86A00); val teal = Color(0xFF0B7F8E); val sea = Color(0xFF0A7FA3); val slate = Color(0xFF3B4F86); val red = Color(0xFFD42B26)
    /** Every department has its own colour, on dots and on the journey line. */
    fun of(who: String?) = when (who) {
        "doctor" -> brand; "nurse" -> pink; "lab" -> violet; "pharmacy" -> green; "billing" -> gold
        "insurance", "insurer" -> insurer; "support" -> teal; "family" -> sea; else -> slate
    }
}
class Sizes(big: Boolean) {
    val small = if (big) 17.sp else 14.sp; val body = if (big) 19.sp else 16.sp; val lead = if (big) 21.sp else 18.sp
    val title = if (big) 27.sp else 24.sp; val head = if (big) 35.sp else 30.sp; val huge = if (big) 57.sp else 52.sp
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
    val colors = lightColorScheme(primary = C.brand, onPrimary = Color.White, primaryContainer = C.sky, onPrimaryContainer = C.ink, secondary = C.brand, onSecondary = Color.White, secondaryContainer = C.sky, onSecondaryContainer = C.ink, tertiary = C.brand, background = C.floor, onBackground = C.ink, surface = Color.White, onSurface = C.ink, surfaceVariant = C.floor, onSurfaceVariant = C.ink2, surfaceTint = Color.White, outline = C.edge, outlineVariant = C.hair, error = C.bad, onError = Color.White, errorContainer = C.badSoft, onErrorContainer = C.bad, surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = C.floor, scrim = C.ink)
    MaterialTheme(colorScheme = colors, typography = type) { CompositionLocalProvider(LocalSizes provides sizes, LocalContentColor provides C.ink, LocalTextStyle provides base, content = content) }
}
