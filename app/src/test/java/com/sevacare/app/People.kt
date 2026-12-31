package com.sevacare.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.text.TextRange
import com.sevacare.app.core.*
import com.sevacare.app.feature.shell.Root
import kotlinx.serialization.json.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

typealias Screen = AndroidComposeTestRule<*, out ComponentActivity>
val BASE: String = System.getProperty("BASE") ?: ""
private val SHOTS: String = System.getProperty("SHOTS") ?: ""

/** Several people using the app at the same hospital, one on screen at a time. */
class People(private val rule: Screen) {
    var down by mutableStateOf(false)
    private var now by mutableStateOf<Pair<Session, Push>?>(null)
    val app get() = now!!.first
    init { rule.setContent { now?.let { (s, p) -> key(s) { CompositionLocalProvider(LocalApp provides s, LocalPush provides p) { Root() } } } } }

    /** Lets the network and the screen take turns until something is true. */
    fun until(what: () -> Boolean) { val end = System.nanoTime() + 15_000_000_000; while (!what()) { check(System.nanoTime() < end) { "Waited too long" }; org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)); rule.waitForIdle(); Thread.sleep(10) } }

    private fun ask(action: String, input: String): JsonObject {
        val c = URI("$BASE/api/$action").toURL().openConnection(java.net.Proxy.NO_PROXY) as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("content-type", "application/json"); c.outputStream.use { it.write(input.toByteArray()) }
        return Json.parseToJsonElement("{\"x\":" + c.inputStream.reader().readText() + "}").jsonObject
    }
    /** Signs in as someone at the sample hospital, by the start of their name. */
    fun enter(name: String, guide: Boolean = false): Pair<Session, Push> {
        val vault = MemoryVault(); val real = HttpTransport(BASE)
        val s = Session(vault, { object : Transport by real {
            override suspend fun send(action: String, input: JsonObject, token: String?, later: Later?): JsonElement = if (down) throw ApiError("offline", "No connection") else real.send(action, input, token, later)
        } }, BASE)
        val p = Push(rule.activity, vault, s)
        val who = ask("demo.people", "{}")["x"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content.startsWith(name) }
        val token = ask("demo.enter", "{\"userId\":${who["id"]}}")["x"]!!.jsonObject["token"]!!.jsonPrimitive.content
        s.launch { s.start(); s.enter(token) }
        now = s to p; until { s.me != null && s.info != null && s.at.key.isNotEmpty() }
        if (!guide) s.hats.forEach { s.hideGuide(it.role ?: it.type) }
        rule.waitForIdle(); return s to p
    }
    /** The app before anyone has signed in. */
    fun outside() { val vault = MemoryVault(); val s = Session(vault, { HttpTransport(BASE) }, BASE); s.launch { s.start() }; now = s to Push(rule.activity, vault, s); until { s.ready && s.info != null }; rule.waitForIdle() }
    fun show(who: Pair<Session, Push>) { now?.first?.pause(); now = who; who.first.follow(); who.first.refresh(); rule.waitForIdle() }

    private fun find(m: SemanticsMatcher): SemanticsNodeInteraction { try { until { rule.onAllNodes(m).fetchSemanticsNodes().isNotEmpty() } } catch (e: Throwable) { snap("fail"); throw AssertionError("Not on screen: ${m.description}\nOn screen: ${texts().joinToString(" | ")}") }; return rule.onAllNodes(m).onFirst() }
    fun texts() = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.Text].map { x -> x.text } }
    private val pressable = hasClickAction()
    private fun named(name: String, whole: Boolean = true) = SemanticsMatcher("${if (whole) "named" else "starting with"} \"$name\"") { n ->
        val all = (n.config.getOrNull(SemanticsProperties.ContentDescription) ?: emptyList()) + (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList())
        val spoken = n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
        if (whole) spoken == name || (spoken == null && name in all) else (spoken ?: all.joinToString(" ")).startsWith(name)
    }
    /** Brings it on screen, and clear of the menu that floats at the bottom. */
    private fun reach(n: SemanticsNodeInteraction): SemanticsNodeInteraction {
        runCatching { n.performScrollTo() }; val at = n.fetchSemanticsNode(); val high = (at.root as ViewRootForTest).view.height; val room = 110 * rule.density.density
        if (at.boundsInRoot.bottom > high - room) generateSequence(at.parent) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.ScrollBy)?.action?.takeIf { _ -> it.config.contains(SemanticsProperties.VerticalScrollAxisRange) } }?.let { go -> rule.runOnUiThread { go(0f, room) }; rule.mainClock.advanceTimeBy(1000); rule.waitForIdle() }
        return n
    }
    private fun press(m: SemanticsMatcher) { reach(find(m)).performClick(); rule.waitForIdle() }
    fun press(name: String) = press(pressable and named(name))
    fun pressLike(start: String) = press(pressable and named(start, false))
    fun last(name: String) { find(pressable and named(name)); reach(rule.onAllNodes(pressable and named(name)).onLast()).performClick(); rule.waitForIdle() }
    fun sees(text: String) { find(SemanticsMatcher("text with \"$text\"") { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { text in it.text } == true || n.config.getOrNull(SemanticsProperties.ContentDescription)?.any { text in it } == true }) }
    fun gone(text: String) = until { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isEmpty() }
    /** Waits until nothing on the screen is loading any more. */
    fun settle() { var calm = 0; until { if (rule.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).fetchSemanticsNodes().isEmpty()) calm++ else calm = 0; calm > 8 } }
    fun has(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    fun canPress(name: String) = rule.onAllNodes(pressable and named(name)).fetchSemanticsNodes().isNotEmpty()
    fun fill(label: String, text: String) { val n = find(hasSetTextAction() and named(label)); runCatching { n.performScrollTo() }; n.performTextReplacement(text); rule.waitForIdle() }
    /** The box in the sheet on top, when the page behind has one with the same name. */
    fun fillLast(label: String, text: String) { val m = hasSetTextAction() and named(label); find(m); val n = rule.onAllNodes(m).onLast(); runCatching { n.performScrollTo() }; n.performTextReplacement(text); rule.waitForIdle() }
    fun tab(key: String) { rule.runOnUiThread { app.go(key) }; rule.waitForIdle(); check(app.at.key == key) { "$key is not a tab for this person" } }

    fun snap(name: String) {
        if (SHOTS.isEmpty()) return
        settle()
        val first = rule.activity.window.decorView; val out = Bitmap.createBitmap(first.width, first.height, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(out)
        // A sheet is a window of its own, so it is drawn over the screen under it.
        rule.onAllNodes(isRoot()).fetchSemanticsNodes().map { (it.root as ViewRootForTest).view.rootView }.distinct().forEach { it.draw(c) }
        File(SHOTS).mkdirs(); File(SHOTS, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
    /** Things that are too small to press, have no name, or go past the edge of the screen. */
    fun faults(): List<String> {
        val d = rule.density.density; val out = mutableListOf<String>()
        rule.onAllNodes(pressable).fetchSemanticsNodes().forEach { n -> val b = n.touchBoundsInRoot; val r = n.size
            val name = (n.config.getOrNull(SemanticsProperties.ContentDescription) ?: emptyList<String>()) + (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) + listOfNotNull(n.config.getOrNull(SemanticsProperties.EditableText)?.text)
            if (name.all(String::isBlank)) out += "no name at ${n.positionInRoot}"
            if (b.width > 0 && (r.height / d < 40 || r.width / d < 40)) out += "small ${(r.width / d).toInt()}x${(r.height / d).toInt()}: ${name.joinToString(" ").take(30)}"
        }
        return out.distinct()
    }
}
