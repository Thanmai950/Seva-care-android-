package com.sevacare.app.core

import androidx.compose.runtime.*
import com.sevacare.app.shared.WORDS
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import java.util.UUID

val LANGS = listOf("en" to "English", "hi" to "हिन्दी", "kn" to "ಕನ್ನಡ", "te" to "తెలుగు")
data class Route(val key: String, val id: String? = null)

/**
 * Who is signed in, what they may see, where they are in the app, and whether the hospital can be reached.
 * One of these lives as long as the app does. Screens read it and are drawn again when it changes.
 */
class Session(private val vault: Vault, private val connect: (server: String) -> Transport, builtIn: String = "", first: String = "", private val scope: CoroutineScope = MainScope()) {
    private val offlineStore = Offline(vault)

    /** The hospital's address. An app made for one hospital has it built in. A trial app opens on the sample hospital. */
    val fixed = builtIn.isNotEmpty()
    var server by mutableStateOf(builtIn.ifEmpty { vault["server"] ?: first }); private set
    private var transport: Transport? = null
    val canStartEmpty get() = transport?.canStartEmpty == true

    var ready by mutableStateOf(false); private set
    var info by mutableStateOf<Row?>(null); private set
    var infoError by mutableStateOf<String?>(null); private set
    var me by mutableStateOf<Row?>(null); private set
    var token by mutableStateOf<String?>(null); private set
    private var hatKey by mutableStateOf(vault["hat"])
    val hats: List<Hat> by derivedStateOf { me?.rows("hats")?.map(::Hat) ?: emptyList() }
    val hat: Hat? by derivedStateOf { hats.find { it.key == hatKey } ?: hats.firstOrNull() }
    val role: String? get() = hat?.role
    var lang by mutableStateOf(vault["lang"] ?: "en"); private set
    var big by mutableStateOf(vault["big"] != null); private set
    /** Asks for the fingerprint or the phone's PIN when the app is opened again. Chosen for each phone, and off again after signing out. */
    var lockOn by mutableStateOf(vault["lock"] != null); private set
    var locked by mutableStateOf(vault["lock"] != null); private set
    private var awaySince = 0L
    var seenGuide by mutableStateOf(vault["guide"]?.split(".")?.toSet() ?: emptySet()); private set
    var toast by mutableStateOf<String?>(null); private set
    /** Goes up whenever the hospital's data may have changed. Screens load again when it does. */
    var tick by mutableIntStateOf(0); private set
    /** Set to the time of the last good answer while there is no internet. */
    var offlineSince by mutableStateOf<Long?>(null); private set
    var waiting by mutableStateOf<List<Saved>>(emptyList()); private set
    /** The screens behind the current one. */
    private val trail = mutableStateListOf<Route>()
    val at: Route get() = trail.lastOrNull() ?: Route("")
    val canGoBack get() = trail.size > 1
    /** Run before signing out, for example to stop notifications on this phone. */
    val beforeLeave = mutableListOf<suspend () -> Unit>()

    private var userId: String? = null
    private var lastGood = System.currentTimeMillis()
    private var sending = false
    private var toastJob: Job? = null; private var soon: Job? = null; private var retry: Job? = null; private var pulse: Job? = null
    private var live: AutoCloseable? = null

    fun t(k: String, vararg v: Pair<String, Any?>): String {
        val all = WORDS[k] ?: return k
        return v.fold(all[LANGS.indexOfFirst { it.first == lang }.coerceAtLeast(0)]) { s, (name, x) -> s.replace("{$name}", x.toString()) }
    }
    fun refresh() { tick++; if (token != null) scope.launch { runCatching { loadMe() } } }
    fun say(m: String) { toast = m; toastJob?.cancel(); toastJob = scope.launch { delay(3500); toast = null } }
    fun has(part: String) = info?.texts("parts")?.contains(part) ?: true

    fun launch(f: suspend CoroutineScope.() -> Unit) = scope.launch(block = f)

    suspend fun call(name: String, input: JsonObject = NOTHING): JsonElement {
        val via = transport ?: throw ApiError("offline", "Choose a hospital first")
        try {
            val out = via.send(name, input, token)
            lastGood = System.currentTimeMillis()
            if (name == "me") { userId = out.row()!!.id; vault["me"] = userId }
            userId?.let { offlineStore.remember(it, name, input, out) }
            if (offlineSince != null) { offlineSince = null; retry?.cancel(); flush() }
            return out
        } catch (e: ApiError) {
            if (e.code == "signed_out" && token != null) clear()
            if (e.code == "offline") {
                lost()
                val user = userId
                if (user != null && Offline.canWait(name)) {
                    waiting = mine(offlineStore.change { it + Saved("${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}", user, name, input, System.currentTimeMillis()) })
                    return obj("queued" to true)
                }
            }
            throw e
        }
    }
    fun recall(name: String, input: JsonObject) = userId?.let { offlineStore.recall(it, name, input) }
    private fun mine(list: List<Saved>) = list.filter { it.user == userId }

    private fun lost() {
        if (offlineSince == null) offlineSince = lastGood
        if (retry?.isActive != true) retry = scope.launch { while (isActive) { delay(8000); if (runCatching { call("public.info") }.isSuccess) { refresh(); break } } }
    }
    /** Sends saved work in the order it was done. Anything the hospital refuses stays on screen with the reason. */
    private fun flush() {
        if (sending || userId == null || offlineStore.outbox().isEmpty()) return
        sending = true
        scope.launch {
            var sent = 0
            try {
                for (x in mine(offlineStore.outbox()).filter { it.failed == null }) {
                    try { transport!!.send(x.name, x.input, token, Later(x.id, x.at)); sent++; offlineStore.change { all -> all.filter { it.id != x.id } } }
                    catch (e: ApiError) { if (e.code in listOf("offline", "server", "signed_out", "slow_down")) break; offlineStore.change { all -> all.map { if (it.id == x.id) it.copy(failed = e.message) else it } } }
                }
            } finally { sending = false; waiting = mine(offlineStore.outbox()); if (sent > 0) refresh() }
        }
    }
    fun dismiss(id: String) = launch { waiting = mine(offlineStore.change { all -> all.filter { it.id != id } }) }

    fun changeLang(l: String) { lang = l; vault["lang"] = l; if (token != null) launch { runCatching { call("me.lang", obj("lang" to l)) } } }
    fun changeBig(on: Boolean) { big = on; vault["big"] = if (on) "1" else null }
    fun changeLock(on: Boolean) { lockOn = on; locked = false; vault["lock"] = if (on) "1" else null }
    fun unlock() { locked = false; awaySince = 0 }
    /** The app went behind something else, such as the camera. Coming back within a minute needs no second unlock. */
    fun away(now: Long = System.currentTimeMillis()) { if (awaySince == 0L) awaySince = now }
    fun here(now: Long = System.currentTimeMillis()) { if (lockOn && me != null && awaySince > 0 && (now - awaySince > AWAY || now < awaySince)) locked = true; awaySince = 0 }
    fun hideGuide(k: String) { seenGuide = seenGuide + k; vault["guide"] = seenGuide.joinToString(".") }

    fun wear(h: Hat) { hatKey = h.key; vault["hat"] = h.key; goFirst() }
    fun goFirst() { trail.clear(); if (me != null) trail += Route(keysFor(hat, info).firstOrNull() ?: "register") }
    /** Opens a tab, or one thing inside it. Someone never lands on a screen that is not theirs. */
    fun go(key: String, id: String? = null) {
        if (key !in keysFor(hat, info) && !(hat == null && key == "emergency")) return goFirst()
        val to = Route(key, id)
        if (to == at) return
        if (id == null) while (trail.size > 1) trail.removeAt(trail.lastIndex)
        if (to != at) trail += to
    }
    fun back() { if (canGoBack) trail.removeAt(trail.lastIndex) }

    /** Checks that a hospital answers at this address, and keeps it. Returns what is wrong, or null. */
    suspend fun choose(address: String): String? {
        val to = if (address == SAMPLE) SAMPLE else normal(address) ?: return "That does not look like a web address"
        transport = connect(to); infoError = null
        return try { info = call("public.info").row(); server = to; vault["server"] = to.takeIf { it != SAMPLE }; null }
        catch (e: ApiError) { transport = null; offlineSince = null; retry?.cancel(); if (e.code == "offline") "No hospital answers at this address. Check it with your hospital" else e.message }
    }
    fun otherHospital() { transport = null; server = ""; vault["server"] = null; info = null }

    private var next: (() -> Unit)? = null
    /** Runs now, or once the app has started. Only for someone signed in. */
    fun whenReady(f: () -> Unit) { if (ready) { if (me != null) f() } else next = f }

    suspend fun start() {
        if (server.isNotEmpty()) {
            transport = connect(server)
            token = vault["token"]
            if (token != null) try { loadMe() } catch (e: ApiError) {
                val id = vault["me"]; val seen = if (e.code == "offline" && id != null) offlineStore.recall(id, "me", NOTHING) else null
                if (seen != null) { userId = id; me = seen.row(); waiting = mine(offlineStore.outbox()) }
            }
            reloadInfo()
            if (server == SAMPLE && infoError == null) again()
            goFirst(); follow()
        }
        ready = true
        if (me != null) next?.invoke()
        next = null
    }
    /** The sample hospital starts fresh each time the app opens, so the same person is signed in to it again. */
    private suspend fun again() {
        val phone = vault["samplePhone"] ?: return
        runCatching {
            val code = call("auth.request", obj("phone" to phone)).row()?.get("demoCode") ?: return
            token = call("auth.verify", obj("phone" to phone, "code" to code)).row()?.get("token") ?: return
            if (loadMe().rows("hats").isEmpty()) clear()
        }.onFailure { clear() }
    }
    /** Hears about changes while the app is open, and asks again every half minute in case a message was missed. */
    fun follow() {
        pause(); val now = token ?: return
        live = transport?.listen(now) { scope.launch { soon?.cancel(); soon = launch { delay(250); refresh() } } }
        pulse = scope.launch { while (isActive) { delay(30_000); refresh() } }
    }
    fun pause() { live?.close(); live = null; pulse?.cancel() }

    suspend fun loadMe(): Row = call("me").row()!!.also { me = it }
    suspend fun reloadInfo() {
        try { info = call("public.info").row(); infoError = null }
        catch (e: ApiError) { val seen = if (e.code == "offline") recall("public.info", NOTHING) else null; if (seen != null) info = seen.row() else infoError = e.message }
    }
    suspend fun enter(new: String) {
        hatKey = null; vault["hat"] = null; token = new; vault["token"] = new.takeIf { server != SAMPLE }
        val m = loadMe(); vault["samplePhone"] = m["phone"].takeIf { server == SAMPLE }; if (lang == "en") lang = m["lang"] ?: "en"
        reloadInfo(); waiting = mine(offlineStore.outbox()); goFirst(); follow()
    }
    suspend fun startEmpty() { val t = transport!!.startEmpty(); reloadInfo(); enter(t) }
    /** Only at the sample hospital: puts this person's session aside and goes on as someone else. */
    suspend fun swap(user: String, name: String) {
        val new = call("demo.enter", obj("userId" to user)).row()?.get("token") ?: return
        ready = false
        try { clear(); enter(new); hat?.let { hideGuide(it.role ?: it.type) }; say("You are now $name") } finally { ready = true }
    }
    suspend fun startAgain() {
        ready = false
        try { clear(); transport!!.startAgain(); reloadInfo(); say("The sample hospital is as it was at first") } finally { ready = true }
    }
    suspend fun leave() {
        for (f in beforeLeave) runCatching { f() }
        runCatching { call("auth.logout") }
        val who = userId; offlineStore.change { all -> all.filter { it.user != who } }
        clear()
    }
    private fun clear() {
        pause(); retry?.cancel(); offlineSince = null; userId = null; waiting = emptyList(); token = null; me = null; hatKey = null; trail.clear()
        changeLock(false)
        for (k in listOf("me", "token", "hat", "samplePhone")) vault[k] = null
        scope.launch { offlineStore.forget() }
    }
    companion object {
        const val SAMPLE = "sample"
        private const val AWAY = 60_000L
        /** A server on your own desk or Wi-Fi: this phone itself, or an address that the internet never uses. */
        private val NEAR = Regex("localhost|127\\..*|10\\.\\d+\\.\\d+\\.\\d+|192\\.168\\.\\d+\\.\\d+|172\\.(1[6-9]|2\\d|3[01])\\.\\d+\\.\\d+|[\\w-]+\\.local")
        /** Accepts `care.example.in` as people write it. Plain http is only for a server on your own desk. */
        fun normal(x: String): String? {
            val s = x.trim().trimEnd('/').let { if (Regex("^https?://").containsMatchIn(it)) it else "https://$it" }
            val u = runCatching { java.net.URI(s) }.getOrNull() ?: return null
            return s.takeIf { u.host != null && (u.host.contains('.') || u.host == "localhost") && u.path.isNullOrEmpty() && u.query == null && u.fragment == null && u.userInfo == null && (u.scheme == "https" || NEAR.matches(u.host)) }
        }
    }
}
