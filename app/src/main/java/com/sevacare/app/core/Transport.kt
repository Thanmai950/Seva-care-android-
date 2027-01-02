package com.sevacare.app.core

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Timer
import java.util.concurrent.TimeUnit
import kotlin.concurrent.schedule
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ApiError(val code: String, override val message: String) : Exception(message)
/** Work done without internet: its own key, so it is never counted twice, and the time it was really done. */
data class Later(val key: String, val at: Long)

/** How requests reach the hospital. */
interface Transport {
    suspend fun send(action: String, input: JsonObject, token: String?, later: Later? = null): JsonElement
    /** Calls back whenever anything changes at the hospital, until closed. Reconnects by itself. */
    fun listen(token: String, onChange: () -> Unit): AutoCloseable
    /** Only the sample hospital can start over as an empty one. */
    val canStartEmpty: Boolean get() = false
    suspend fun startEmpty(): String = error("Only in the sample hospital")
    /** Goes back to how the sample hospital was at first. */
    suspend fun startAgain(): Unit = error("Only in the sample hospital")
}

class HttpTransport(private val server: String) : Transport {
    private val http = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).pingInterval(30, TimeUnit.SECONDS)
        // The hospital's address answers by itself. Following it elsewhere could hand the sign-in to another server.
        .followRedirects(false).followSslRedirects(false).build()

    override suspend fun send(action: String, input: JsonObject, token: String?, later: Later?): JsonElement {
        val request = Request.Builder().url("$server/api/$action").post(input.toString().toRequestBody(JSON)).apply {
            header("user-agent", AGENT)
            token?.let { header("authorization", "Bearer $it") }
            later?.let { header("x-once", it.key); header("x-at", it.at.toString()) }
        }.build()
        val (ok, text) = suspendCancellableCoroutine { c ->
            val call = http.newCall(request)
            c.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) { if (c.isActive) c.resumeWithException(ApiError("offline", "No connection to the hospital. Check your internet and try again")) }
                override fun onResponse(call: Call, response: Response) {
                    val out = runCatching { response.use { it.isSuccessful to it.body.string() } }
                    if (c.isActive) out.fold({ c.resume(it) }, { c.resumeWithException(ApiError("offline", "The connection was lost. Try again")) })
                }
            })
        }
        val body = runCatching { Json.parseToJsonElement(text) }.getOrNull() ?: throw ApiError("server", "The hospital’s server gave an answer the app could not read")
        if (!ok) { val e = body.row(); throw ApiError(e?.get("code") ?: "server", e?.get("message") ?: "Something went wrong. Try again") }
        return body
    }

    override fun listen(token: String, onChange: () -> Unit): AutoCloseable = object : WebSocketListener(), AutoCloseable {
        private val timer = Timer(true); private var wait = 1000L
        @Volatile private var stopped = false
        @Volatile private var socket: WebSocket = open()
        private fun open() = http.newWebSocket(Request.Builder().url("$server/live").build(), this)
        private fun again() { if (!stopped) { wait = (wait * 2).coerceAtMost(30_000); runCatching { timer.schedule(wait) { if (!stopped) socket = open() } } } }
        override fun onOpen(webSocket: WebSocket, response: Response) { wait = 1000; webSocket.send(token) }
        override fun onMessage(webSocket: WebSocket, text: String) = onChange()
        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null) }
        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = again()
        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = again()
        override fun close() { stopped = true; timer.cancel(); socket.close(1000, null) }
    }
    private companion object {
        val JSON = "application/json".toMediaType()
        /** The phone's model, so that its owner knows it in the list of signed-in devices. */
        val AGENT = "SevaCare Android (${(android.os.Build.MODEL ?: "phone").filter { it in ' '..'~' && it !in "()" }.take(40).ifBlank { "phone" }}) ${com.sevacare.app.BuildConfig.VERSION_NAME}"
    }
}
