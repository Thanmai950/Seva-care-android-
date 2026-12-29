package com.sevacare.app.core

import com.sevacare.app.shared.CAN_WAIT
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable
data class Saved(val id: String, val user: String, val name: String, val input: JsonObject, val at: Long, val failed: String? = null)

/**
 * What the app keeps on the phone so it still works when the internet drops.
 * Screens a person has opened stay readable for half a day. Small bedside work is saved and sent later.
 * Everything here belongs to one person and is wiped when they sign out.
 */
class Offline(private val vault: Vault) {
    /** One change at a time, so two answers arriving together never lose each other's note of what is kept. */
    private val turn = Mutex()
    private fun list(): List<Pair<String, Long>> = runCatching { Json.parseToJsonElement(vault["seen"]!!).jsonArray.map { it.jsonArray[0].jsonPrimitive.content to it.jsonArray[1].jsonPrimitive.long } }.getOrDefault(emptyList())
    private fun key(user: String, name: String, input: JsonObject) = "seen:$user:$name:$input"

    suspend fun remember(user: String, name: String, input: JsonObject, data: JsonElement) {
        if (name !in KEEP) return
        turn.withLock {
            val key = key(user, name, input); val now = System.currentTimeMillis()
            val all = listOf(key to now) + list().filter { it.first != key }
            all.drop(MOST).forEach { vault[it.first] = null }
            vault[key] = obj("at" to now, "data" to data).toString()
            vault["seen"] = JsonArray(all.take(MOST).map { JsonArray(listOf(JsonPrimitive(it.first), JsonPrimitive(it.second))) }).toString()
        }
    }
    fun recall(user: String, name: String, input: JsonObject): JsonElement? =
        vault[key(user, name, input)]?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }?.takeIf { it["at"]!!.jsonPrimitive.long > System.currentTimeMillis() - OLD }?.get("data")
    suspend fun forget() = turn.withLock { vault.keys().filter { it == "seen" || it.startsWith("seen:") }.forEach { vault[it] = null } }

    fun outbox(): List<Saved> = vault["outbox"]?.let { runCatching { Json.decodeFromString<List<Saved>>(it) }.getOrNull() } ?: emptyList()
    suspend fun change(f: (List<Saved>) -> List<Saved>): List<Saved> = turn.withLock { f(outbox()).also { vault["outbox"] = Json.encodeToString(it) } }

    companion object {
        fun canWait(name: String) = name in CAN_WAIT
        private val KEEP = setOf("me", "public.info", "home", "care", "bill", "family.list", "care.list", "chart", "tasks.list", "my.work", "beds", "theatre.day")
        private const val OLD = 12 * 3_600_000L
        private const val MOST = 40
    }
}
