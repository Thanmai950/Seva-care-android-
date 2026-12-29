package com.sevacare.app.core

import androidx.compose.runtime.Immutable
import kotlinx.serialization.json.*

/**
 * One record from the hospital. The server checks every value and decides which ones a person may see,
 * so a missing value is normal here and never an error.
 */
@Immutable
data class Row(val json: JsonObject) {
    private fun value(k: String) = (json[k] as? JsonPrimitive)?.takeUnless { it is JsonNull }
    /** The text, or nothing. */
    operator fun get(k: String): String? = value(k)?.content?.takeIf { it.isNotEmpty() }
    fun s(k: String): String = get(k) ?: ""
    fun n(k: String): Long = num(k) ?: 0
    fun num(k: String): Long? = value(k)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
    fun dec(k: String): Double? = value(k)?.doubleOrNull
    fun yes(k: String): Boolean = value(k)?.booleanOrNull ?: false
    fun row(k: String): Row? = (json[k] as? JsonObject)?.let(::Row)
    fun rows(k: String): List<Row> = json[k].rows()
    fun texts(k: String): List<String> = (json[k] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
    val id: String get() = s("id")
    fun with(vararg pairs: Pair<String, Any?>) = Row(JsonObject(json + obj(*pairs)))
}

fun JsonElement?.rows(): List<Row> = (this as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let(::Row) } ?: emptyList()
fun JsonElement?.row(): Row? = (this as? JsonObject)?.let(::Row)

/** Builds what is sent to the hospital. */
fun obj(vararg pairs: Pair<String, Any?>): JsonObject = JsonObject(pairs.associate { (k, v) -> k to json(v) })
private fun json(v: Any?): JsonElement = when (v) {
    null -> JsonNull
    is JsonElement -> v
    is Row -> v.json
    is String -> JsonPrimitive(v)
    is Number -> JsonPrimitive(v)
    is Boolean -> JsonPrimitive(v)
    is Iterable<*> -> JsonArray(v.map(::json))
    is Map<*, *> -> JsonObject(v.entries.associate { it.key.toString() to json(it.value) })
    else -> error("Cannot send ${v::class.simpleName}")
}
/** The same, leaving out what is not known. */
fun some(vararg pairs: Pair<String, Any?>): JsonObject = obj(*pairs.filter { it.second != null }.toTypedArray())
val NOTHING = JsonObject(emptyMap())
