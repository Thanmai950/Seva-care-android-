package com.sevacare.app.core

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * A sample hospital inside the app, to try it without a server. It runs the server's own rules in a hidden page,
 * on made-up people, with no way out to the internet. Everything resets when the app is closed.
 * Only the debug and trial builds carry it.
 */
class SampleTransport(private val context: Context) : Transport {
    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<String>>(); private val count = AtomicInteger()
    private val listeners = ConcurrentHashMap.newKeySet<() -> Unit>()
    private var page: WebView? = null; private val ready = CompletableDeferred<Unit>()
    override val canStartEmpty = true

    inner class Bridge {
        @JavascriptInterface fun answer(id: Int, text: String) { waiting.remove(id)?.complete(text) }
        @JavascriptInterface fun changed() { listeners.forEach { it() } }
        @JavascriptInterface fun ready() { ready.complete(Unit) }
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    private suspend fun page(): WebView = withContext(Dispatchers.Main) {
        page ?: WebView(context).apply {
            page = this
            settings.javaScriptEnabled = true; settings.blockNetworkLoads = true; settings.allowContentAccess = false; settings.allowFileAccess = false
            addJavascriptInterface(Bridge(), "Phone")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) = when (request.url.toString()) {
                    HOME -> WebResourceResponse("text/html", "utf-8", "<!doctype html><script src=\"hospital.js\"></script>".byteInputStream())
                    HOME + "hospital.js" -> WebResourceResponse("text/javascript", "utf-8", context.assets.open("hospital.js"))
                    else -> WebResourceResponse("text/plain", "utf-8", "".byteInputStream())
                }
            }
            loadUrl(HOME)
        }
    }
    private suspend fun ask(what: JsonObject): JsonElement {
        val view = page()
        withTimeoutOrNull(20_000) { ready.await() } ?: throw ApiError("old_phone", "The sample hospital needs a newer Android System WebView. Update it in the Play Store, then try again")
        val id = count.incrementAndGet(); val answer = CompletableDeferred<String>(); waiting[id] = answer
        withContext(Dispatchers.Main) { view.evaluateJavascript("hospital.ask($id, ${what})", null) }
        val out = Json.parseToJsonElement(answer.await()).jsonObject
        out["error"].row()?.let { throw ApiError(it["code"] ?: "server", it["message"] ?: "Something went wrong. Try again") }
        return out["data"] ?: JsonNull
    }
    override suspend fun send(action: String, input: JsonObject, token: String?, later: Later?) = ask(obj("action" to action, "input" to input, "token" to token, "later" to later?.let { obj("key" to it.key, "at" to it.at) }))
    override suspend fun startEmpty(): String = ask(obj("empty" to true)).jsonPrimitive.content
    override fun listen(token: String, onChange: () -> Unit): AutoCloseable { listeners += onChange; return AutoCloseable { listeners -= onChange } }
    private companion object { const val HOME = "https://sample.invalid/" }
}
