package com.sevacare.app.core

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.function
import com.dokar.quickjs.evaluate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * A sample hospital inside the app, to try it without a server. It runs the server's own rules on made-up people,
 * with a small JavaScript engine that is part of the app. It uses nothing of the phone's browser, so it works the
 * same on every phone, and it cannot reach the internet. Everything resets when the app is closed, or with Start the sample again.
 * Only the debug and trial builds carry it.
 */
class SampleTransport(private val script: () -> String) : Transport {
    private val turn = Mutex(); private var engine: QuickJs? = null
    /** One thread with room for deep calls. */
    private val desk: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)
    override val canStartEmpty = true

    private suspend fun open(): QuickJs = engine ?: QuickJs.create(desk).also { js ->
        js.function<Int, String>("phoneRandom") { n -> ByteArray(n).also(SecureRandom()::nextBytes).hex() }
        js.function<String, String>("phoneSha256") { x -> MessageDigest.getInstance("SHA-256").digest(x.bytes()).hex() }
        js.function("phonePbkdf2") { a -> SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec((a[0] as String).toCharArray(), (a[1] as String).toByteArray(), (a[2] as Number).toInt(), 256)).encoded.hex() }
        js.evaluate<Any?>(script(), "hospital.js")
        engine = js
    }
    private suspend fun ask(what: JsonObject): JsonElement = withContext(desk) {
        // Once a question has started it runs to its end, even when the page that asked is gone. Stopped halfway, the engine fails the next question.
        val text = turn.withLock { withContext(NonCancellable) { open().evaluate<String>("await hospital($what)") } }
        val out = Json.parseToJsonElement(text).jsonObject
        out["error"].row()?.let { throw ApiError(it["code"] ?: "server", it["message"] ?: "Something went wrong. Try again") }
        out["data"] ?: JsonNull
    }
    override suspend fun send(action: String, input: JsonObject, token: String?, later: Later?) = ask(obj("action" to action, "input" to input, "token" to token, "later" to later?.let { obj("key" to it.key, "at" to it.at) }))
    override suspend fun startEmpty(): String = ask(obj("empty" to true)).jsonPrimitive.content
    override suspend fun startAgain() = withContext(desk) { turn.withLock { engine?.close(); engine = null } }
    /** One phone is the whole hospital here, so nobody else changes anything. */
    override fun listen(token: String, onChange: () -> Unit) = AutoCloseable {}

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.bytes() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
