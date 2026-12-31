package com.sevacare.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevacare.app.core.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

enum class Keys { Text, Number, Decimal, Phone, Capitals, Address }
/** Numbers stay numbers, whatever is pasted: commas and signs are taken out as the person types. */
fun cleaned(x: String, keys: Keys, max: Int) = when (keys) { Keys.Number -> x.filter(Char::isDigit); Keys.Decimal -> x.filter { it.isDigit() || it == '.' }; Keys.Capitals -> x.uppercase(); else -> x }.take(max)

@Composable
fun Field(label: String, value: String, change: (String) -> Unit, hint: String? = null, keys: Keys = Keys.Text, many: Boolean = false, max: Int = 4000, prefix: String? = null, icon: String? = null, fill: ContentType? = null, secret: Boolean = false, modifier: Modifier = Modifier) {
    val act = remember { MutableInteractionSource() }; val focused by act.collectIsFocusedAsState(); var shown by remember { mutableStateOf(false) }; val ground = well
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Small(label, Modifier.clearAndSetSemantics {}, w = 5)
        BasicTextField(value, { change(cleaned(it, keys, max)) }, Modifier.fillMaxWidth().semantics { contentDescription = label; fill?.let { contentType = it } }, textStyle = LocalTextStyle.current.copy(color = C.ink), singleLine = !many, visualTransformation = if (secret && !shown) PasswordVisualTransformation() else VisualTransformation.None, minLines = if (many) 3 else 1, interactionSource = act, cursorBrush = SolidColor(C.brand),
            keyboardOptions = KeyboardOptions(capitalization = if (secret) KeyboardCapitalization.None else if (keys == Keys.Text) KeyboardCapitalization.Sentences else if (keys == Keys.Capitals) KeyboardCapitalization.Characters else KeyboardCapitalization.None, keyboardType = if (secret) KeyboardType.Password else when (keys) { Keys.Number -> KeyboardType.Number; Keys.Decimal -> KeyboardType.Decimal; Keys.Phone -> KeyboardType.Phone; Keys.Address -> KeyboardType.Uri; else -> KeyboardType.Text })) { inner ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(ground, CONTROL).border(if (focused) 2.dp else 1.dp, if (focused) C.brand else C.edge, CONTROL).padding(horizontal = 14.dp, vertical = 11.dp), Arrangement.spacedBy(8.dp), if (many) Alignment.Top else Alignment.CenterVertically) {
                icon?.let { Icon(it, 20.dp, C.ink2) }; prefix?.let { T(it, w = 5, color = C.brand) }; Box(Modifier.weight(1f)) { inner() }
            }
        }
        hint?.let { Small(it, color = C.ink3) }
        if (secret && value.isNotEmpty()) Btn(if (shown) "Hide the password" else "Show the password", Look.Quiet) { shown = !shown }
    }
}
/** Finds rows as the person types. Shown only when a list is long enough to need it. */
@Composable fun Search(value: String, change: (String) -> Unit, label: String = "Search", hint: String? = null) = Field(label, value, change, hint, icon = "search")

@Composable
private fun OpensBox(label: String, shown: String, hint: String?, icon: String, open: () -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    Small(label, Modifier.clearAndSetSemantics {}, w = 5)
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CONTROL).background(well).border(1.dp, C.edge, CONTROL).clickable(role = Role.Button, onClick = open).semantics { contentDescription = "$label, ${shown.ifEmpty { "not chosen" }}" }.padding(horizontal = 14.dp, vertical = 11.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { T(shown.ifEmpty { "Choose" }, Modifier.weight(1f).clearAndSetSemantics {}, color = if (shown.isEmpty()) C.ink3 else C.ink); Icon(icon, 20.dp, C.ink2) }
    hint?.let { Small(it, color = C.ink3) }
}
/** A day, as 2026-12-31. `typed` starts with typing, which is quicker for a date of birth. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: String, change: (String) -> Unit, hint: String? = null, min: String? = null, max: String? = null, typed: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    OpensBox(label, value.takeIf { it.isNotEmpty() }?.let { "${dateLabel(it)} ${it.take(4)}" } ?: "", hint, "calendar") { open = true }
    if (open) {
        fun ms(d: String) = LocalDate.parse(d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val from = min?.let(::ms); val to = max?.let(::ms)
        val state = remember { DatePickerState(Locale.forLanguageTag("en-IN"), value.takeIf { it.isNotEmpty() }?.let(::ms), initialDisplayMode = if (typed) DisplayMode.Input else DisplayMode.Picker, selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = (from == null || utcTimeMillis >= from) && (to == null || utcTimeMillis <= to) }) }
        DatePickerDialog({ open = false }, { Btn("Choose", on = state.selectedDateMillis != null) { change(Instant.ofEpochMilli(state.selectedDateMillis!!).atOffset(ZoneOffset.UTC).toLocalDate().toString()); open = false } }, dismissButton = { Btn("Cancel", Look.Quiet) { open = false } }) { DatePicker(state, title = { Small(label, Modifier.padding(start = 24.dp, top = 16.dp)) }) }
    }
}
/** A time of day, as 08:30. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, value: String, change: (String) -> Unit, hint: String? = null) {
    var open by remember { mutableStateOf(false) }
    OpensBox(label, value, hint, "clock") { open = true }
    if (open) {
        val state = rememberTimePickerState(value.take(2).toIntOrNull() ?: 9, value.takeLast(2).toIntOrNull() ?: 0, true)
        AlertDialog({ open = false }, { Btn("Choose") { change("%02d:%02d".format(Locale.ENGLISH, state.hour, state.minute)); open = false } }, dismissButton = { Btn("Cancel", Look.Quiet) { open = false } }, title = { Lead(label) }, text = { TimeInput(state) }, containerColor = Color.White)
    }
}

typealias Option = Pair<String, String>
@Composable
fun Chip(label: String, on: Boolean, enabled: Boolean, role: Role, press: () -> Unit) = Box(Modifier.heightIn(min = 44.dp).clip(PILL).background(if (on) C.brand else well).border(1.dp, if (on) C.brand else C.line, PILL).clickable(enabled, role = role, onClick = press).semantics { if (role == Role.RadioButton) selected = on else toggleableState = androidx.compose.ui.state.ToggleableState(on) }.padding(horizontal = 15.dp, vertical = 8.dp), Alignment.Center) { T(label, size = S.small, w = 5, color = if (on) Color.White else C.ink) }

/** One choice from a few. A long list becomes a searchable one that closes once something is chosen. */
@Composable
fun Pick(label: String, options: List<Option>, value: String?, change: (String) -> Unit) {
    if (options.size <= 9) return Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Small(label, w = 5); FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { options.forEach { (k, name) -> Chip(name, k == value, true, Role.RadioButton) { change(k) } } } }
    var q by remember { mutableStateOf("") }; var open by remember { mutableStateOf(false) }
    val chosen = options.find { it.first == value }
    if (chosen != null && !open) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Small(label, w = 5); Row(Modifier.fillMaxWidth().background(well, CONTROL).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) { T(chosen.second, Modifier.weight(1f), w = 5); Btn("Change", Look.Quiet, a11y = "Change ${label.lowercase()}") { q = ""; open = true } } }
    else Stack(6) {
        Search(q, { q = it }, label, "Type to search ${options.size} choices")
        val found = options.filter { matches(q, it.second) }.take(60)
        Column(Modifier.fillMaxWidth().heightIn(max = 264.dp).clip(CONTROL).border(1.dp, C.hair, CONTROL).verticalScroll(rememberScrollState()).selectableGroup()) {
            found.forEachIndexed { i, (k, name) -> if (i > 0) Hair(); Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(if (k == value) C.goodSoft else Color.White).clickable(role = Role.RadioButton) { change(k); open = false }.semantics { selected = k == value }.padding(12.dp)) { T(name, w = if (k == value) 6 else 4) } }
            if (found.isEmpty()) Muted("Nothing matches", Modifier.padding(12.dp))
        }
    }
}
/** Any number of choices, or up to `most`. */
@Composable
fun Checks(label: String, options: List<Option>, value: List<String>, most: Int = 0, change: (List<String>) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    Small(label, w = 5); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { options.forEach { (k, name) -> val on = k in value; Chip(name, on, true, Role.Checkbox) { if (on) change(value - k) else if (most == 0 || value.size < most) change(value + k) } } }
}
@Composable
fun Toggle(label: String, value: Boolean, hint: String? = null, change: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value, role = Role.Switch, onValueChange = change), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) { T(label, w = 5); hint?.let { Small(it) } }; Switch(value, null, colors = SwitchDefaults.colors(checkedTrackColor = C.brand, checkedThumbColor = Color.White, uncheckedTrackColor = C.edge, uncheckedThumbColor = Color.White, uncheckedBorderColor = C.edge))
}
/** The usual end of a form: what went wrong, and the button. */
@Composable fun Send(d: Doer, label: String, on: Boolean = true, look: Look = Look.Main, press: () -> Unit) { Problem(d); Btn(label, look, busy = d.busy != null, on = on, full = true, press = press) }
@Composable fun typing(first: String = "") = remember { mutableStateOf(first) }

/** Six boxes for the code sent to a phone. It is one field underneath, so pasting and filling in from a message work. */
@Composable
fun CodeField(label: String, value: String, hint: String, change: (String) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val act = remember { MutableInteractionSource() }; val focused by act.collectIsFocusedAsState(); val ground = well
    // Ready to type in as soon as it appears, unless it is already filled in.
    val here = remember { FocusRequester() }; LaunchedEffect(Unit) { if (value.isEmpty()) here.requestFocus() }
    Small(label, Modifier.clearAndSetSemantics {}, w = 5)
    BasicTextField(value, { change(cleaned(it, Keys.Number, 6)) }, Modifier.fillMaxWidth().focusRequester(here).semantics { contentDescription = label; contentType = ContentType.SmsOtpCode }, textStyle = LocalTextStyle.current.copy(color = Color.Transparent), singleLine = true, interactionSource = act, cursorBrush = SolidColor(Color.Transparent), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) { inner ->
        Box {
            Box(Modifier.size(1.dp)) { inner() }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { repeat(6) { i -> val now = focused && i == value.length.coerceAtMost(5)
                Box(Modifier.weight(1f).height(50.dp).background(ground, CONTROL).border(if (now) 2.dp else 1.dp, if (now || i < value.length) C.brand else C.edge, CONTROL), Alignment.Center) { T(value.getOrNull(i)?.toString() ?: "", Modifier.clearAndSetSemantics {}, S.title, 6) } } }
        }
    }
    Small(hint, color = C.ink3)
}
/** Two or three views of one page, or ways to do one thing. */
@Composable
fun Segments(label: String, options: List<Option>, value: String, pale: Boolean = false, change: (String) -> Unit) = Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(IntrinsicSize.Min).background(C.deep, PILL).padding(4.dp).selectableGroup().semantics { contentDescription = label }, Arrangement.spacedBy(4.dp)) {
    options.forEach { (k, name) -> val on = k == value; Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp).clip(PILL).background(if (!on) Color.Transparent else if (pale) Color.White else C.brand).clickable(role = Role.RadioButton) { change(k) }.semantics { selected = on }.padding(horizontal = 4.dp, vertical = 6.dp), Alignment.Center) { T(name, size = 13.sp, w = 5, align = TextAlign.Center, color = if (on && pale) C.brand else if (on) Color.White else C.ink2) } }
}
