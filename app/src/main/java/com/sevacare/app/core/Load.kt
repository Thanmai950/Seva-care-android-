package com.sevacare.app.core

import androidx.compose.runtime.*
import kotlinx.serialization.json.*

val LocalApp = staticCompositionLocalOf<Session> { error("No session") }

class Loaded {
    var data by mutableStateOf<JsonElement?>(null); internal set
    var error by mutableStateOf<String?>(null); internal set
    val row: Row? get() = data.row()
    val rows: List<Row> get() = data.rows()
    /** A yes or no, a number or a text that is the whole answer. */
    val text: String? get() = (data as? JsonPrimitive)?.contentOrNull
}

/** Loads one screen's data and keeps it fresh. While new data loads the old stays on screen, unless it belongs to something else. Null input loads nothing. */
@Composable
fun load(name: String, input: JsonObject? = NOTHING): Loaded {
    val app = LocalApp.current; val out = remember(name, input) { Loaded() }
    LaunchedEffect(out, app.tick, app.token) {
        if (input == null) return@LaunchedEffect
        try { out.data = app.call(name, input); out.error = null }
        catch (e: ApiError) {
            val seen = if (e.code == "offline") app.recall(name, input) else null
            if (seen != null) out.data = seen else if (out.data == null) out.error = e.message
        }
    }
    return out
}

/** Runs one change at a time, keeps what went wrong next to the button, and refreshes the screen after. */
class Doer(private val app: Session) {
    var busy by mutableStateOf<String?>(null); private set
    var error by mutableStateOf<String?>(null)
    fun run(name: String, input: JsonObject = NOTHING, done: String? = null, tag: String = name, then: (JsonElement) -> Unit = {}) {
        if (busy != null) return
        busy = tag; error = null
        app.launch {
            try {
                val out = app.call(name, input)
                app.refresh()
                if (out.row()?.yes("queued") == true) app.say("Saved on this phone. It will be sent when the internet is back") else done?.let(app::say)
                busy = null; then(out)
            } catch (e: ApiError) { error = e.message } finally { busy = null }
        }
    }
}
@Composable fun doer(): Doer { val app = LocalApp.current; return remember { Doer(app) } }
