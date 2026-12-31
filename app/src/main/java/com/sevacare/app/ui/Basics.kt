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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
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
fun T(text: String, modifier: Modifier = Modifier, size: TextUnit = S.body, w: Int = 4, color: Color = Color.Unspecified, align: TextAlign? = null, lines: Int = Int.MAX_VALUE, struck: Boolean = false, heading: Boolean = false, line: Boolean = false, spread: Boolean = false) {
    val high = if (size.value >= 30) 1.12f else if (size.value >= 24) 1.25f else 1.4f
    Text(text, if (heading) modifier.semantics { heading() } else modifier, color = color.takeOrElse { LocalContentColor.current }, fontSize = size, lineHeight = size * high, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis,
        textDecoration = if (struck) TextDecoration.LineThrough else if (line) TextDecoration.Underline else null, style = LocalTextStyle.current.copy(fontWeight = when { heading || w == 8 -> FontWeight.ExtraBold; w == 6 -> FontWeight.Bold; w == 5 -> FontWeight.SemiBold; else -> FontWeight.Normal }, fontFeatureSettings = "tnum", letterSpacing = if (spread) .05.em else if (size.value >= 24) (-.02).em else 0.em))
}
@Composable fun Small(text: String, modifier: Modifier = Modifier, color: Color = if (LocalWall.current) C.onBrand else C.ink2, w: Int = 4, align: TextAlign? = null, lines: Int = Int.MAX_VALUE) = T(text, modifier, S.small, w, color, align, lines)
@Composable fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) = T(text, modifier, color = if (LocalWall.current) C.onBrand else C.ink2, align = align)
@Composable fun Lead(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) = T(text, modifier, S.lead, 6, color)

private val MARK = listOf("M5 3.5h14A1.5 1.5 0 0 1 20.5 5v14a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 19V5A1.5 1.5 0 0 1 5 3.5Z", "M12 8v8M8 12h8")
private val PATHS = HashMap<String, List<Path>>()
@Composable
fun Icon(name: String, size: Dp = 20.dp, color: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    val paths = remember(name) { PATHS.getOrPut(name) { (if (name == "mark") MARK else ICONS.getValue(name)).map { PathParser().parsePathString(it).toPath() } } }
    Canvas(modifier.size(size)) { val k = this.size.width / 24f; withTransform({ scale(k, k, androidx.compose.ui.geometry.Offset.Zero) }) { paths.forEach { drawPath(it, color, style = Stroke(if (name == "mark") 2.4f else 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
}
/** A white cross in a square, on emerald. */
@Composable fun Logo(size: Dp = 40.dp) = Box(Modifier.size(size).background(if (LocalWall.current) Color.White.copy(alpha = .12f) else C.brand, RoundedCornerShape(size * .28f)), Alignment.Center) { Icon("mark", size * .54f, Color.White) }
/** The soft emerald shadow under a white card. */
fun Modifier.lift(shape: Shape = ROUND, more: Boolean = false) = shadow(if (more) 14.dp else 7.dp, shape, ambientColor = C.brand.copy(alpha = .22f), spotColor = C.brand.copy(alpha = if (more) .55f else .32f))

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
    if (roomy) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
        CompositionLocalProvider(LocalRoom provides (room - 20.dp) / 2) { Column(Modifier.weight(1.15f), Arrangement.spacedBy(20.dp), content = left); Column(Modifier.weight(1f), Arrangement.spacedBy(20.dp), content = right) }
    } else { Stack(content = left); Stack(content = right) }
}
/** Equal boxes, as many in a row as fit. */
@Composable
fun <X> Tiles(list: List<X>, min: Dp, gap: Int = 12, modifier: Modifier = Modifier, fill: Boolean = false, item: @Composable (X) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val n = ((maxWidth + gap.dp) / (min + gap.dp)).toInt().coerceIn(1, if (fill) list.size.coerceAtLeast(1) else Int.MAX_VALUE)
    Column(verticalArrangement = Arrangement.spacedBy(gap.dp)) { list.chunked(n).forEach { row -> Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(gap.dp)) { row.forEach { Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { item(it) } }; repeat(n - row.size) { Spacer(Modifier.weight(1f)) } } } }
}
@Composable fun Hair() = Box(Modifier.fillMaxWidth().height(1.dp).background(C.hair))

/* Controls */
val CONTROL = RoundedCornerShape(14.dp); val CARD = CONTROL; val ROUND = RoundedCornerShape(20.dp); val PILL = RoundedCornerShape(26.dp)
/** Whether this lies on the green head. */
val LocalWall = compositionLocalOf { false }
/** Whether this part of the screen already lies on white. A section on the warm floor of a big screen makes its own white panel. */
val LocalOnCard = compositionLocalOf { false }
/** Whether the nearest ground is warm white, so that what lies on it turns white. */
val LocalPale = compositionLocalOf { false }
/** The ground of inputs, chips, icons and rows: warm on white, white on warm. */
val well: Color @Composable get() = if (LocalWall.current) Color.White.copy(alpha = .12f) else if (LocalPale.current) Color.White else C.floor
@Composable fun OnCard(pale: Boolean = false, content: @Composable () -> Unit) = CompositionLocalProvider(LocalOnCard provides true, LocalWall provides false, LocalPale provides pale, LocalContentColor provides C.ink, content = content)
/** A box for one thing: warm on the white sheet of a phone, white on the floor of a big screen. */
@Composable
fun Block(modifier: Modifier = Modifier, gap: Int = 8, content: @Composable ColumnScope.() -> Unit) { val inside = LocalOnCard.current; val back = well
    Column(modifier.fillMaxWidth().then(if (inside) Modifier else Modifier.lift()).clip(if (inside) CARD else ROUND).background(if (inside) back else Color.White), Arrangement.spacedBy(gap.dp)) { OnCard(!inside || back == C.floor) { this@Column.content() } } }
/** The space inside a white or emerald card on a phone. */
val CARD_PAD = 16.dp
enum class Look { Main, Line, Plain, Quiet, Danger, Pay }

/** `Main` is the main button: emerald, or white on an emerald card. `Line` is a second one in mint, `Pay` settles what is owed. */
@Composable
fun Btn(label: String, look: Look = Look.Main, icon: String? = null, busy: Boolean = false, on: Boolean = true, full: Boolean = false, a11y: String? = null, modifier: Modifier = Modifier, after: Boolean = false, press: () -> Unit) {
    val quiet = look == Look.Quiet; val wall = LocalWall.current; val pale = wall && look == Look.Main
    val fore = when { !on -> C.ink3; pale -> C.brand; look == Look.Main || look == Look.Pay -> Color.White; look == Look.Danger -> C.bad; wall -> Color.White; else -> C.brand }
    val back = when { quiet -> Color.Transparent; !on -> C.deep; pale -> Color.White; look == Look.Main -> C.brand; look == Look.Pay -> C.bad; look == Look.Line -> C.mint; look == Look.Danger -> C.badTile; else -> well }
    CompositionLocalProvider(LocalContentColor provides fore) {
        Row((if (full) modifier.fillMaxWidth() else modifier).defaultMinSize(48.dp, if (full) 48.dp else 44.dp).clip(PILL).background(back)
            .clickable(on && !busy, role = Role.Button, onClick = press).then(if (a11y != null) Modifier.clearAndSetSemantics { contentDescription = a11y; role = Role.Button; if (!on || busy) disabled(); onClick { press(); true } } else Modifier)
            .padding(horizontal = if (quiet) 8.dp else 18.dp, vertical = 8.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            if (busy) Spin(18.dp, fore) else if (icon != null && !after) Icon(icon, 18.dp)
            T(label, Modifier.weight(1f, false), w = 6, align = TextAlign.Center, line = quiet)
            if (icon != null && after && !busy) Icon(icon, 18.dp)
        }
    }
}
@Composable
fun IconBtn(icon: String, label: String, color: Color = LocalContentColor.current, modifier: Modifier = Modifier, on: Boolean = true, press: () -> Unit) =
    Box(modifier.size(44.dp).clip(CircleShape).clickable(on, role = Role.Button, onClickLabel = null, onClick = press).semantics { contentDescription = label }, Alignment.Center) { Icon(icon, 20.dp, color) }

/** For steps that are hard to take back. The first press asks, the second one does it. */
@Composable
fun Sure(label: String, sure: String, look: Look = Look.Main, icon: String? = null, full: Boolean = false, busy: Boolean = false, on: Boolean = true, a11y: String? = null, done: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (ask) { LaunchedEffect(Unit) { delay(6000); ask = false }; Btn(sure, Look.Danger, full = full) { ask = false; done() } }
    else Btn(label, look, icon, busy, on, full, a11y = a11y) { ask = true }
}
@Composable fun Spin(size: Dp = 28.dp, color: Color = C.brand) = CircularProgressIndicator(Modifier.size(size), color, if (size > 20.dp) 3.dp else 2.dp)

enum class Tone(val fore: Color, val back: Color) { Plain(C.ink2, C.deep), Bad(C.bad, C.badTile), Good(C.brand, C.mint), Warn(C.bad, C.badSoft), Lime(C.brand, C.sun) }
@Composable
fun Tag(text: String, tone: Tone = Tone.Plain, icon: String? = null) { val fore = if (tone == Tone.Plain && LocalWall.current) Color.White else tone.fore
    Row(Modifier.clip(PILL).background(if (tone == Tone.Plain && LocalWall.current) well else tone.back).padding(horizontal = 10.dp, vertical = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { icon?.let { Icon(it, 14.dp, fore) }; T(text, size = S.small * .93f, color = fore, w = 5) }
}
@Composable
fun Notice(tone: Tone = Tone.Bad, icon: String = "alert", content: @Composable ColumnScope.() -> Unit) = Row(Modifier.fillMaxWidth().clip(CARD).background(if (tone == Tone.Plain) well else if (tone == Tone.Bad) C.badSoft else tone.back).padding(horizontal = 14.dp, vertical = 12.dp).semantics(mergeDescendants = true) { if (tone == Tone.Bad) liveRegion = LiveRegionMode.Assertive }, Arrangement.spacedBy(12.dp)) {
    OnCard(true) { CompositionLocalProvider(LocalContentColor provides if (tone == Tone.Bad) C.bad else tone.fore) { Icon(icon, 20.dp, modifier = Modifier.padding(top = 2.dp)); Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp), content = content) } }
}
@Composable fun Notice(text: String, tone: Tone = Tone.Bad, icon: String = "alert") = Notice(tone, icon) { T(text) }
/** What went wrong with the last press, next to the button. */
@Composable fun Problem(d: Doer) { d.error?.let { Notice(it) } }
@Composable fun Empty(text: String, icon: String = "check", modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { Icon(icon, 28.dp, C.ink2); Muted(text, Modifier.widthIn(max = 340.dp), TextAlign.Center) }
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

private val DEPT = mapOf("doctor" to "doctor", "nurse" to "care", "lab" to "lab", "imaging" to "scan", "pharmacy" to "pill", "billing" to "bill", "insurance" to "shield", "insurer" to "shield", "support" to "help", "driver" to "ambulance", "family" to "family", "reception" to "staff", "admin" to "setup", "chairman" to "chart", "board" to "vote")
/** A department's own small icon. */
@Composable fun Dot(who: String?) = Box(Modifier.size(22.dp).background(C.deep, CircleShape).clearAndSetSemantics {}, Alignment.Center) { Icon(DEPT[who] ?: "staff", 13.dp, C.brand) }
/** How long something has waited, and whether that is too long. */
@Composable
fun Wait(from: Long, limit: Long? = null) { val app = LocalApp.current; val m = since(from); val late = limit != null && limit > 0 && m > limit; Tag(if (late) app.t("late", "x" to app.span(m - limit!!)) else app.span(m), if (late) Tone.Bad else Tone.Plain, if (late) "alert" else "clock") }

/** The two circles behind an emerald card. */
fun DrawScope.rings() { val x = size.width - 40.dp.toPx(); val y = 50.dp.toPx(); drawCircle(Color.White.copy(alpha = .07f), 130.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y), style = Stroke(1.5.dp.toPx())); drawCircle(Color.White.copy(alpha = .05f), 70.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y)) }
/** Whatever is inside lies on emerald. */
@Composable fun OnWall(content: @Composable () -> Unit) = CompositionLocalProvider(LocalContentColor provides Color.White, LocalWall provides true, LocalPale provides false, LocalOnCard provides false, content = content)
@Composable fun Kick(text: String, modifier: Modifier = Modifier, title: Boolean = false) = T(text.uppercase(), modifier.clearAndSetSemantics { contentDescription = text; if (title) heading() }, 12.sp, 5, if (LocalWall.current) C.onBrand else C.ink3, spread = true)
/** The ground of an emerald card: a little lighter in one corner. */
fun Modifier.emerald(shape: Shape = ROUND) = lift(shape, true).clip(shape).background(Brush.linearGradient(listOf(C.brand, C.brand, Color(0xFF1A615B))))
/** One emerald card for the thing that matters most on a page. */
@Composable fun Ticket(modifier: Modifier = Modifier, gap: Int = 10, press: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().emerald().then(if (press != null) Modifier.clickable(role = Role.Button, onClick = press) else Modifier).padding(CARD_PAD), Arrangement.spacedBy(gap.dp)) { OnWall { this@Column.content() } }
/** The dashed line where a ticket would be torn, with a notch at each side. */
@Composable fun CutLine() = Canvas(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp)) {
    val out = CARD_PAD.toPx(); drawLine(Color.White.copy(alpha = .3f), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(size.width, 0f), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
    for (x in listOf(-out, size.width + out)) drawCircle(C.canvas, 9.dp.toPx(), androidx.compose.ui.geometry.Offset(x, 0f))
}

/**
 * A screen that scrolls: its name and buttons, then its cards on the pale ground.
 * `big` is a number beside the name. With `deep` the head is one emerald card, and `big` is the number that matters.
 */
@Composable
fun Page(heading: String? = null, back: (() -> Unit)? = null, narrow: Boolean = false, aside: (@Composable FlowRowScope.() -> Unit)? = null, kick: String? = null, big: String? = null, sub: String? = null, side: Pair<String, String>? = null, alert: String? = null, deep: Boolean = false, hero: (@Composable () -> Unit)? = null, scroll: ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) {
    val wide = wideScreen; val flat = wide && LocalOnCard.current; val number = big.takeIf { !it.isNullOrEmpty() }
    @Composable fun beside() = side?.let { Column(horizontalAlignment = Alignment.End) { T(it.first, size = 18.sp, w = 6); Small(it.second) } }
    @Composable fun acts() { if (alert != null || aside != null) Wrap(8) { alert?.let { Tag(it, Tone.Warn) }; aside?.invoke(this) } }
    @Composable fun returns() { back?.let { IconBtn("back", "Back", modifier = (if (LocalWall.current || flat) Modifier else Modifier.lift(CircleShape)).background(well, CircleShape), press = it) } }
    Column(Modifier.fillMaxSize().background(if (flat) Color.White else C.canvas).verticalScroll(scroll).imePadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = if (narrow) 1000.dp else 1360.dp).fillMaxWidth().padding(horizontal = if (wide) 24.dp else 16.dp).padding(top = if (wide) 24.dp else 12.dp, bottom = if (wide) 40.dp else 24.dp), Arrangement.spacedBy(if (wide) 20.dp else 14.dp)) {
            if (deep && heading != null) Column(Modifier.fillMaxWidth().emerald().drawWithContent { clipRect { rings() }; drawContent() }.padding(horizontal = if (wide) 24.dp else CARD_PAD, vertical = if (wide) 20.dp else CARD_PAD), Arrangement.spacedBy(14.dp)) { OnWall {
                val words: @Composable RowScope.() -> Unit = { Column(Modifier.weight(1f)) {
                    if (number != null) { Kick(heading, title = true); T(number, size = if (number.length > 9) 28.sp else if (number.length > 5) 32.sp else 36.sp, w = 8) }
                    else { kick?.takeIf { it.isNotEmpty() }?.let { Kick(it) }; T(heading, size = 23.sp, heading = true) }
                    sub?.takeIf { it.isNotEmpty() }?.let { T(it, Modifier.padding(top = 2.dp), color = C.onBrand) } } }
                Across(gap = 14) { returns(); words(); beside(); if (wide) acts() }; hero?.invoke(); if (!wide) acts() } }
            else if (heading != null) CompositionLocalProvider(LocalPale provides !flat) { Column(Modifier, Arrangement.spacedBy(10.dp)) {
                Across {
                    returns()
                    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                        T(heading, size = if (heading.length > 18 && !wide) 21.sp else if (wide && !flat) 27.sp else 23.sp, heading = true)
                        if (number != null) Wrap { Box(Modifier.background(C.mint, PILL).padding(horizontal = 12.dp, vertical = 3.dp)) { T(number, w = 6, color = C.brand) }; sub?.takeIf { it.isNotEmpty() }?.let { Muted(it) } }
                        else sub?.takeIf { it.isNotEmpty() }?.let { Muted(it) }
                    }
                    beside(); if (wide && !flat) acts()
                }; if (!wide || flat) acts() } }
            CompositionLocalProvider(LocalPale provides !flat) { content() }
        }
    }
}
@Composable fun Section(heading: String, aside: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val inside = LocalOnCard.current; val pale = inside && LocalPale.current
    Stack(12, if (inside) Modifier else Modifier.lift().clip(ROUND).background(Color.White).padding(if (wideScreen) 20.dp else CARD_PAD)) { OnCard(pale) { Across { T(heading, Modifier.weight(1f), S.lead, 6, heading = true); aside?.invoke() }; content() } }
}
/** `thick` draws a line around it, for the one that cannot wait. */
@Composable fun Card(edge: Color = C.hair, thick: Boolean = false, back: Color = Color.Unspecified, press: (() -> Unit)? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val inside = LocalOnCard.current; val shape = if (inside) CARD else ROUND; val ground = back.takeOrElse { if (inside) well else Color.White }
    Column(modifier.fillMaxWidth().then(if (inside) Modifier else Modifier.lift(shape)).clip(shape).background(ground).then(if (thick) Modifier.border(2.dp, edge, shape) else Modifier).then(if (press != null) Modifier.clickable(role = Role.Button, onClick = press) else Modifier).padding(if (inside) 14.dp else CARD_PAD), Arrangement.spacedBy(12.dp)) { OnCard(ground != Color.White) { content() } }
}
@Composable fun Panel(back: Color = Color.Unspecified, press: (() -> Unit)? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) { val ground = back.takeOrElse { well }
    Column(modifier.fillMaxWidth().clip(CARD).background(ground).then(if (press != null) Modifier.clickable(role = Role.Button, onClick = press) else Modifier).padding(14.dp), Arrangement.spacedBy(8.dp)) { OnCard(ground != Color.White) { content() } } }

/** Set where an icon or a face should stand out. */
val LocalFirst = compositionLocalOf { false }
/** An icon on a small square: mint, emerald when `lit`, red for a warning. */
@Composable fun Tile(icon: String, lit: Boolean = false, red: Boolean = false) { val on = lit || LocalFirst.current; val wall = LocalWall.current
    Box(Modifier.size(38.dp).background(if (red) C.badTile else if (wall) Color.White.copy(alpha = .14f) else if (on) C.brand else C.mint, RoundedCornerShape(12.dp)), Alignment.Center) { Icon(icon, 19.dp, if (red) C.bad else if (on || wall) Color.White else C.brand) } }

/** Rows, each on its own ground. A row that opens something is one button. On a phone the rows of a page are white cards of their own. */
@Composable
fun <X> Rows(list: List<X>, item: @Composable (X) -> Unit) {
    if (list.isEmpty()) return
    val inside = LocalOnCard.current; val loose = !inside && !wideScreen; val back = if (loose) Color.White else if (inside) well else C.floor
    Column(if (inside || loose) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().lift().clip(ROUND).background(Color.White).padding(16.dp), Arrangement.spacedBy(8.dp)) { OnCard(back == C.floor) { list.forEach { x -> Box(Modifier.fillMaxWidth().then(if (loose) Modifier.lift(CARD) else Modifier).clip(CARD).background(back)) { item(x) } } } }
}
@Composable
fun Item(press: (() -> Unit)? = null, label: String? = null, dim: Boolean = false, on: Boolean = true, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).then(if (press != null) Modifier.clickable(on, label, Role.Button, onClick = press) else Modifier).alpha(if (dim) .6f else 1f).padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically, content)
/** A row that goes somewhere: a name, a line under it, and an arrow. */
@Composable fun Go(title: String, under: String? = null, on: Boolean = true, before: (@Composable () -> Unit)? = null, press: () -> Unit) = Item(press, on = on) { before?.invoke(); Grow { T(title, w = 5); if (!under.isNullOrEmpty()) Small(under) }; Icon("right", 18.dp, C.ink2) }

@Composable fun Amount(label: String, value: String, strong: Boolean = false) = Across { if (strong) T(label, Modifier.weight(1f), w = 6) else Muted(label, Modifier.weight(1f)); T(value, size = if (strong) S.lead else S.body, w = if (strong) 6 else 5) }
@Composable fun Meter(part: Float, color: Color = C.brand, back: Color = C.hair, modifier: Modifier = Modifier, label: String? = null) = Box(modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(back).then(if (label != null) Modifier.semantics { contentDescription = label; progressBarRangeInfo = ProgressBarRangeInfo(part.coerceIn(0f, 1f), 0f..1f) } else Modifier)) { Box(Modifier.fillMaxHeight().fillMaxWidth(part.coerceIn(0f, 1f)).background(color, RoundedCornerShape(5.dp))) }
/** Moves back and forward through days, weeks or months. */
@Composable fun Stepper(unit: String, label: String, last: Boolean = false, move: (Int) -> Unit) = Beside(4) { IconBtn("back", "$unit before", modifier = Modifier.background(well, CircleShape)) { move(-1) }; T(label, Modifier.padding(horizontal = 4.dp), w = 5); if (last) Spacer(Modifier.size(44.dp)) else IconBtn("back", "$unit after", modifier = Modifier.scale(-1f, 1f).background(well, CircleShape)) { move(1) } }
@Composable fun Figure(label: String, value: String, bad: Boolean = false, under: String? = null) = Column { Small(label); T(value, size = S.title, w = 6, color = if (bad) C.bad else Color.Unspecified); under?.let { Small(it) } }

/** One measured value, on its own tile. */
class Reading(val label: String, val value: String, val bad: Boolean = false, val under: String? = null)
class ReadingList { val all = mutableListOf<Reading>(); fun add(label: String, value: String, bad: Boolean = false, under: String? = null) { all += Reading(label, value, bad, under) } }
@Composable
fun Reads(fill: ReadingList.() -> Unit) = Tiles(ReadingList().apply(fill).all, 130.dp, 10) { r -> Column(Modifier.background(if (r.bad) C.badSoft else well, CARD).padding(horizontal = 14.dp, vertical = 10.dp).semantics(true) {}) { Small(r.label); T(r.value, size = 17.sp, w = 6, color = if (r.bad) C.bad else C.ink); r.under?.let { Small(it) } } }

/** One figure at the head of a page: what it counts, the number, and a note under it. `lit` is the first one to look at. */
class Stat(val label: String, val value: String, val icon: String, val note: String? = null, val tone: Tone = Tone.Plain, val lit: Boolean = false)
@Composable
fun Stats(vararg list: Stat?) = Tiles(list.filterNotNull(), if (LocalRoom.current >= 1000.dp) 210.dp else if (LocalRoom.current >= 700.dp) 300.dp else if (LocalRoom.current >= 450.dp) 225.dp else 140.dp, 12, fill = true) { x ->
    val red = x.tone == Tone.Bad || x.tone == Tone.Warn
    Column((if (x.lit) Modifier.emerald() else Modifier.lift().clip(ROUND).background(Color.White)).heightIn(min = 92.dp).padding(14.dp).semantics(true) {}, Arrangement.SpaceBetween) {
        CompositionLocalProvider(LocalContentColor provides if (x.lit) Color.White else C.ink, LocalWall provides x.lit) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Small(x.label, Modifier.weight(1f), w = 5); Box(Modifier.size(30.dp).background(if (x.lit) Color.White.copy(alpha = .14f) else if (red) C.badTile else C.mint, RoundedCornerShape(10.dp)), Alignment.Center) { Icon(x.icon, 16.dp, if (x.lit) Color.White else if (red) C.bad else C.brand) } }
            Column(Modifier.padding(top = 6.dp), Arrangement.spacedBy(4.dp)) { T(x.value, size = 21.sp, w = 8); x.note?.let { if (x.tone == Tone.Plain) Small(it) else Tag(it, x.tone) } }
        }
    }
}
