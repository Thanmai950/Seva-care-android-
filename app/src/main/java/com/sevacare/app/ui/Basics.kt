package com.sevacare.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.shared.ICONS
import kotlinx.coroutines.delay

/** One clock for the whole app, so waiting times move without loading anything. */
object Clock { var now by mutableLongStateOf(System.currentTimeMillis()) }
@Composable fun RunClock() = LaunchedEffect(Unit) { while (true) { Clock.now = System.currentTimeMillis(); delay(20_000) } }
/** Minutes that have passed, kept up to date. */
fun since(ms: Long) = ((Clock.now - ms) / 60_000).coerceAtLeast(0)
fun today() = isoDay(Clock.now)
fun Session.span(min: Long): String = when {
    min < 60 -> "$min ${t("min")}"
    min < 2880 -> "${min / 60} ${t("hour")}" + if (min % 60 > 0) " ${min % 60} ${t("min")}" else ""
    else -> "${Math.round(min / 1440.0)} ${t("days")}"
}
fun stepWord(key: String) = if (key == "care") "careStep" else key
/** The patient on screen, for patients and attenders. */
val Session.pid get() = hat?.patientId ?: ""
val Session.ofPatient get() = hat?.patientId?.let { obj("patientId" to it) }

/** Text in the app's own sizes. `w` is the weight: 4, 5, 6 or 8. A heading is always the heaviest. */
@Composable
fun T(text: String, modifier: Modifier = Modifier, size: TextUnit = S.body, w: Int = 4, color: Color = Color.Unspecified, align: TextAlign? = null, lines: Int = Int.MAX_VALUE, struck: Boolean = false, heading: Boolean = false) {
    val line = if (size.value >= 30) 1.12f else if (size.value >= 24) 1.25f else 1.4f
    Text(text, if (heading) modifier.semantics { heading() } else modifier, color = color.takeOrElse { LocalContentColor.current }, fontSize = size, lineHeight = size * line, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis,
        textDecoration = if (struck) TextDecoration.LineThrough else null, style = LocalTextStyle.current.copy(fontWeight = when { heading || w == 8 -> FontWeight.ExtraBold; w == 6 -> FontWeight.Bold; w == 5 -> FontWeight.SemiBold; else -> FontWeight.Normal }, fontFeatureSettings = "tnum"))
}
@Composable fun Small(text: String, modifier: Modifier = Modifier, color: Color = if (LocalWall.current) C.onBrand else C.ink2, w: Int = 4, align: TextAlign? = null, lines: Int = Int.MAX_VALUE) = T(text, modifier, S.small, w, color, align, lines)
@Composable fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) = T(text, modifier, color = if (LocalWall.current) C.onBrand else C.ink2, align = align)
@Composable fun Lead(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) = T(text, modifier, S.lead, 6, color)

private val PATHS = HashMap<String, List<Path>>()
@Composable
fun Icon(name: String, size: Dp = 22.dp, color: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val paths = remember(name) { PATHS.getOrPut(name) { ICONS.getValue(name).map { PathParser().parsePathString(it).toPath() } } }
    Canvas(modifier.size(size)) { val k = this.size.width / 24f; withTransform({ scale(k, k, androidx.compose.ui.geometry.Offset.Zero) }) { paths.forEach { drawPath(it, color, style = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
}
@Composable fun Mark(size: Dp = 28.dp) = Canvas(Modifier.size(size)) { val k = this.size.width / 28f; withTransform({ scale(k, k, androidx.compose.ui.geometry.Offset.Zero) }) { drawPath(Path().apply { moveTo(7f, 26f); lineTo(7f, 17f); lineTo(19f, 9f); lineTo(19f, 2f) }, C.sun, style = Stroke(6f, join = StrokeJoin.Round)) } }

/** The mark on its dark blue tile. */
@Composable fun Logo(size: Dp = 44.dp) = Box(Modifier.size(size).background(C.night, RoundedCornerShape(size * .32f)), Alignment.Center) { Mark(size * .6f) }

/* Arranging */
@Composable fun Stack(gap: Int = 16, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(gap.dp), content = content)
@Composable fun Across(modifier: Modifier = Modifier, gap: Int = 12, top: Boolean = false, content: @Composable RowScope.() -> Unit) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(gap.dp), if (top) Alignment.Top else Alignment.CenterVertically, content)
@Composable fun Beside(gap: Int = 8, content: @Composable RowScope.() -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(gap.dp), verticalAlignment = Alignment.CenterVertically, content = content)
@Composable fun RowScope.Grow(gap: Int = 0, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.weight(1f), Arrangement.spacedBy(gap.dp), content = content)
@Composable fun Wrap(gap: Int = 8, modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) = FlowRow(modifier, Arrangement.spacedBy(gap.dp), Arrangement.spacedBy(gap.dp), Alignment.CenterVertically, content = content)
/** Two things at the ends of a line, one under the other when there is no room. */
@Composable fun Ends(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) = FlowRow(modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content = content)
/** Side by side where there is room, otherwise one after the other. */
@Composable
fun Columns(left: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit) {
    val room = LocalRoom.current
    if (roomy) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(40.dp)) {
        CompositionLocalProvider(LocalRoom provides (room - 40.dp) / 2) { Column(Modifier.weight(1.15f), Arrangement.spacedBy(24.dp), content = left); Column(Modifier.weight(1f), Arrangement.spacedBy(24.dp), content = right) }
    } else { Stack(24, content = left); Stack(24, content = right) }
}
/** Equal boxes, as many in a row as fit. */
@Composable
fun <X> Tiles(list: List<X>, min: Dp, gap: Int = 12, modifier: Modifier = Modifier, fill: Boolean = false, item: @Composable (X) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val n = ((maxWidth + gap.dp) / (min + gap.dp)).toInt().coerceIn(1, if (fill) list.size.coerceAtLeast(1) else Int.MAX_VALUE)
    Column(verticalArrangement = Arrangement.spacedBy(gap.dp)) { list.chunked(n).forEach { row -> Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(gap.dp)) { row.forEach { Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { item(it) } }; repeat(n - row.size) { Spacer(Modifier.weight(1f)) } } } }
}
@Composable fun Hair() = Box(Modifier.fillMaxWidth().height(1.dp).background(C.hair))

/* Controls */
val CONTROL = RoundedCornerShape(14.dp); val CARD = RoundedCornerShape(16.dp); val ROUND = RoundedCornerShape(20.dp)
/** The soft blue shadow under every card. */
fun Modifier.lift(shape: Shape = ROUND) = shadow(10.dp, shape, false, Color(0x331640A0), Color(0x3D1640A0)).background(Color.White, shape)
/** Whether this part of the screen already lies on a white card. A section on the floor makes its own. */
val LocalOnCard = compositionLocalOf { false }
@Composable fun OnCard(content: @Composable () -> Unit) = CompositionLocalProvider(LocalOnCard provides true, LocalWall provides false, LocalPale provides false, LocalContentColor provides C.ink, content = content)
/** The ground of the nearest card, so that a quiet button on a pale panel turns white. */
val LocalPale = compositionLocalOf { false }
enum class Look { Main, Line, Plain, Quiet, Danger }

/** `Main` is the main button. `Line` is the one way forward. */
@Composable
fun Btn(label: String, look: Look = Look.Main, icon: String? = null, busy: Boolean = false, on: Boolean = true, full: Boolean = false, dark: Boolean = false, a11y: String? = null, modifier: Modifier = Modifier, press: () -> Unit) {
    val quiet = look == Look.Quiet; val wall = LocalWall.current
    val fore = when { !on -> C.ink3; wall && look == Look.Main -> C.brandDark; wall && quiet -> Color.White; dark -> Color.White; look == Look.Main -> Color.White; look == Look.Danger -> C.bad; look == Look.Quiet -> C.brand; look == Look.Plain -> C.brandDark; else -> C.ink }
    val back = when { quiet -> Color.Transparent; !on -> C.floor; look == Look.Main -> if (wall) Color.White else C.brand; look == Look.Line -> C.sun; dark -> Color.Transparent; look == Look.Danger || LocalPale.current -> Color.White; else -> C.sky }
    val edge = when { quiet || (on && (look == Look.Main || look == Look.Line)) -> null; !on -> C.hair; look == Look.Danger -> C.bad; dark -> Color(0x8CFFFFFF); else -> null }
    CompositionLocalProvider(LocalContentColor provides fore) {
        Row((if (full) modifier.fillMaxWidth() else modifier).defaultMinSize(minHeight = 48.dp).clip(CONTROL).background(back).then(if (edge != null) Modifier.border(1.dp, edge, CONTROL) else Modifier)
            .clickable(on && !busy, role = Role.Button, onClick = press).then(if (a11y != null) Modifier.clearAndSetSemantics { contentDescription = a11y; role = Role.Button; if (!on || busy) disabled(); onClick { press(); true } } else Modifier)
            .padding(horizontal = if (quiet) 8.dp else 20.dp, vertical = 8.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (busy) Spin(18.dp, fore) else if (icon != null) Icon(icon, 20.dp)
            T(label, Modifier.weight(1f, false), w = 6, align = TextAlign.Center)
        }
    }
}
@Composable
fun IconBtn(icon: String, label: String, color: Color = C.ink, modifier: Modifier = Modifier, on: Boolean = true, press: () -> Unit) =
    Box(modifier.size(48.dp).clip(CONTROL).clickable(on, role = Role.Button, onClickLabel = null, onClick = press).semantics { contentDescription = label }, Alignment.Center) { Icon(icon, color = color) }

/** For steps that are hard to take back. The first press asks, the second one does it. */
@Composable
fun Sure(label: String, sure: String, look: Look = Look.Main, icon: String? = null, full: Boolean = false, busy: Boolean = false, on: Boolean = true, a11y: String? = null, done: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (ask) { LaunchedEffect(Unit) { delay(6000); ask = false }; Btn(sure, Look.Danger, full = full) { ask = false; done() } }
    else Btn(label, look, icon, busy, on, full, a11y = a11y) { ask = true }
}
@Composable fun Spin(size: Dp = 28.dp, color: Color = C.brand) = CircularProgressIndicator(Modifier.size(size), color, if (size > 20.dp) 3.dp else 2.dp)

enum class Tone(val fore: Color, val back: Color) { Plain(C.brandDark, C.sky), Bad(C.bad, C.badSoft), Good(C.good, C.goodSoft), Warn(C.warn, C.warnSoft) }
@Composable
fun Tag(text: String, tone: Tone = Tone.Plain, icon: String? = null) = Row(Modifier.clip(RoundedCornerShape(9.dp)).background(tone.back).padding(horizontal = 9.dp, vertical = 3.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
    icon?.let { Icon(it, 14.dp, tone.fore) }; Small(text, color = tone.fore, w = 5)
}
@Composable
fun Notice(tone: Tone = Tone.Bad, icon: String = "alert", content: @Composable ColumnScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().clip(CARD).background(tone.back).padding(14.dp).semantics(mergeDescendants = true) { if (tone == Tone.Bad) liveRegion = LiveRegionMode.Assertive }, Arrangement.spacedBy(12.dp)) {
        CompositionLocalProvider(LocalContentColor provides tone.fore, LocalPale provides true, LocalOnCard provides true) { Icon(icon, 20.dp, modifier = Modifier.padding(top = 2.dp)); Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp), content = content) }
    }
@Composable fun Notice(text: String, tone: Tone = Tone.Bad, icon: String = "alert") = Notice(tone, icon) { T(text) }
/** What went wrong with the last press, next to the button. */
@Composable fun Problem(d: Doer) { d.error?.let { Notice(it) } }
@Composable fun Empty(text: String, icon: String = "check", modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { Tile(icon, large = true); Muted(text, Modifier.widthIn(max = 340.dp), TextAlign.Center) }
@Composable
fun Loading(error: String? = null) {
    val app = LocalApp.current
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        if (error != null) { Notice(error); Btn("Try again", Look.Plain) { app.refresh() } } else Box(Modifier.semantics { contentDescription = "Loading" }) { Spin() }
    }
}
/** Shows the content once there is some, and says so while there is none. */
@Composable fun Show(l: Loaded, content: @Composable (Row) -> Unit) { val d = l.row; if (d != null) content(d) else Loading(l.error) }
@Composable fun ShowList(l: Loaded, content: @Composable (List<Row>) -> Unit) { if (l.data != null) content(l.rows) else Loading(l.error) }

@Composable fun Dot(who: String?) = Box(Modifier.size(12.dp).clip(CircleShape).background(C.of(who)))
/** How long something has waited, and whether that is too long. */
@Composable
fun Wait(from: Long, limit: Long? = null) { val app = LocalApp.current; val m = since(from); val late = limit != null && limit > 0 && m > limit; Tag(if (late) app.t("late", "x" to app.span(m - limit!!)) else app.span(m), if (late) Tone.Bad else Tone.Plain, if (late) "alert" else "clock") }

/** The bottom edge of the blue wall: a slow curve down to the floor. */
fun DrawScope.bow(color: Color, bottom: Float = size.height, depth: Float = 26.dp.toPx()) = drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, bottom - depth); quadraticTo(size.width / 2, bottom + depth * .7f, 0f, bottom - depth); close() }, color)
/** A screen that scrolls, with its name on top. On a phone the name stands on the blue wall. `dip` ends the wall higher up, behind a card. */
@Composable
fun Page(heading: String? = null, back: (() -> Unit)? = null, narrow: Boolean = false, aside: (@Composable FlowRowScope.() -> Unit)? = null, top: (@Composable ColumnScope.() -> Unit)? = null, dip: Dp? = null, content: @Composable ColumnScope.() -> Unit) {
    val wide = wideScreen; val pad = if (roomy) 32.dp else 16.dp
    Column(Modifier.fillMaxSize().background(C.floor).verticalScroll(rememberScrollState()).imePadding(), horizontalAlignment = Alignment.Start) {
        val size = Modifier.widthIn(max = if (narrow) 800.dp else 1200.dp).fillMaxWidth()
        if (heading != null || top != null) Box((if (wide) Modifier else Modifier.fillMaxWidth().drawBehind { bow(C.brand, dip?.toPx() ?: this.size.height) }).then(size)) {
            CompositionLocalProvider(LocalContentColor provides if (wide) C.ink else Color.White, LocalPale provides !wide, LocalWall provides !wide) {
                Column(Modifier.fillMaxWidth().padding(start = pad, end = pad, top = if (wide) pad else 8.dp, bottom = if (wide || dip != null) 0.dp else 28.dp), Arrangement.spacedBy(12.dp)) {
                    if (heading != null) Ends { Beside(4) { back?.let { IconBtn("back", "Back", LocalContentColor.current, press = it) }; T(heading, Modifier.weight(1f, false), S.title, 6, heading = true) }; if (aside != null) Wrap(12) { aside() } }
                    top?.invoke(this)
                }
            }
        }
        Column(size.padding(start = pad, end = pad, top = if (wide) 24.dp else if (dip != null) 18.dp else if (heading != null || top != null) 4.dp else pad, bottom = 64.dp), Arrangement.spacedBy(if (wide) 24.dp else 18.dp)) { content() }
    }
}
/** Whether this lies on the blue wall. */
val LocalWall = compositionLocalOf { false }
@Composable fun Section(heading: String, aside: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val inside = LocalOnCard.current
    Stack(12, if (inside) Modifier else Modifier.lift().padding(16.dp)) { OnCard { Across { T(heading, Modifier.weight(1f), S.lead, 6, heading = true); aside?.invoke() }; content() } }
}
@Composable fun Card(edge: Color = C.hair, thick: Boolean = false, back: Color = Color.White, press: (() -> Unit)? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val inside = LocalOnCard.current; val shape = if (inside) CARD else ROUND
    Column((if (inside) modifier.fillMaxWidth().clip(shape).background(back) else modifier.fillMaxWidth().lift(shape).clip(shape).background(back)).then(if (inside || thick) Modifier.border(if (thick) 2.dp else 1.dp, edge, shape) else Modifier).then(if (press != null) Modifier.clickable(role = Role.Button, onClick = press) else Modifier).padding(16.dp), Arrangement.spacedBy(12.dp)) { OnCard { content() } }
}
@Composable fun Panel(back: Color = C.sky, press: (() -> Unit)? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().clip(CARD).background(back).then(if (press != null) Modifier.clickable(role = Role.Button, onClick = press) else Modifier).padding(16.dp), Arrangement.spacedBy(8.dp)) { CompositionLocalProvider(LocalOnCard provides true, LocalPale provides true) { content() } }

/** An icon on its own colour. */
@Composable fun Tile(icon: String, color: Color = C.brand, large: Boolean = false) = Box(Modifier.size(if (large) 56.dp else 44.dp).background(lerp(color, Color.White, .88f), RoundedCornerShape(if (large) 18.dp else 14.dp)), Alignment.Center) { Icon(icon, if (large) 28.dp else 23.dp, color) }

/** Rows with hairlines between them. A row that opens something is one button. */
@Composable
fun <X> Rows(list: List<X>, item: @Composable (X) -> Unit) {
    if (list.isEmpty()) return
    Column(if (LocalOnCard.current) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().lift().padding(horizontal = 16.dp, vertical = 4.dp)) { OnCard { list.forEachIndexed { i, x -> if (i > 0) Hair(); item(x) } } }
}
@Composable
fun Item(press: (() -> Unit)? = null, label: String? = null, dim: Boolean = false, on: Boolean = true, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).then(if (press != null) Modifier.clickable(on, label, Role.Button, onClick = press) else Modifier).alpha(if (dim) .6f else 1f).padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically, content)
/** A row that goes somewhere: a name, a line under it, and an arrow. */
@Composable fun Go(title: String, under: String? = null, on: Boolean = true, before: (@Composable () -> Unit)? = null, press: () -> Unit) = Item(press, on = on) { before?.invoke(); Grow { T(title, w = 5); if (!under.isNullOrEmpty()) Small(under) }; Icon("right", 18.dp, C.ink2) }

@Composable fun Amount(label: String, value: String, strong: Boolean = false) = Across { if (strong) T(label, Modifier.weight(1f), w = 6) else Muted(label, Modifier.weight(1f)); T(value, size = if (strong) S.lead else S.body, w = if (strong) 6 else 5) }
@Composable fun Meter(part: Float, color: Color = C.brand, back: Color = C.hair, modifier: Modifier = Modifier, label: String? = null) = Box(modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(back).then(if (label != null) Modifier.semantics { contentDescription = label; progressBarRangeInfo = ProgressBarRangeInfo(part.coerceIn(0f, 1f), 0f..1f) } else Modifier)) { Box(Modifier.fillMaxHeight().fillMaxWidth(part.coerceIn(0f, 1f)).background(color, RoundedCornerShape(5.dp))) }
/** Moves back and forward through days, weeks or months. */
@Composable fun Stepper(unit: String, label: String, last: Boolean = false, move: (Int) -> Unit) = Beside(4) { IconBtn("back", "$unit before", LocalContentColor.current) { move(-1) }; T(label, w = 5); if (last) Spacer(Modifier.size(48.dp)) else IconBtn("back", "$unit after", LocalContentColor.current, modifier = Modifier.scale(-1f, 1f)) { move(1) } }
@Composable fun Figure(label: String, value: String, bad: Boolean = false, under: String? = null) = Column { Small(label); T(value, size = S.title, w = 6, color = if (bad) C.bad else Color.Unspecified); under?.let { Small(it) } }

/** One measured value, on its own tile. */
class Reading(val label: String, val value: String, val bad: Boolean = false, val under: String? = null)
class ReadingList { val all = mutableListOf<Reading>(); fun add(label: String, value: String, bad: Boolean = false, under: String? = null) { all += Reading(label, value, bad, under) } }
@Composable
fun Reads(fill: ReadingList.() -> Unit) = Tiles(ReadingList().apply(fill).all, 130.dp, 10) { r -> Column(Modifier.background(if (r.bad) C.badSoft else C.sky, CARD).padding(12.dp).semantics(true) {}) { Small(r.label); T(r.value, size = S.title, w = 8, color = if (r.bad) C.bad else C.ink); r.under?.let { Small(it) } } }
