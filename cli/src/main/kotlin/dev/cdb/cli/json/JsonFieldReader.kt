package dev.cdb.cli.json

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import kotlin.math.floor

internal class JsonFieldReader private constructor(
    private val json: JsonObject,
    private val problems: MutableList<String>,
) {
    constructor(json: JsonObject) : this(json, mutableListOf())

    val problem: String? get() = problems.firstOrNull()

    fun string(name: String): String = (present(name) as? JsonString)?.value ?: "".also { reject(name, "a string") }

    fun nullableString(name: String): String? {
        val value = present(name)
        if (value == JsonNull) return null
        return (value as? JsonString)?.value ?: null.also { reject(name, "a string or null") }
    }

    fun optionalString(name: String): String? {
        if (json.fields[name] == null) return null
        return nullableString(name)
    }

    fun long(name: String): Long {
        val number = (present(name) as? JsonNumber)?.value
        if (number == null || number != floor(number)) return 0L.also { reject(name, "an integer") }
        return number.toLong()
    }

    fun double(name: String): Double = (present(name) as? JsonNumber)?.value ?: 0.0.also { reject(name, "a number") }

    fun stringList(name: String): List<String> {
        val items = (present(name) as? JsonArray)?.items
        val texts = items?.filterIsInstance<JsonString>()?.map { text -> text.value }
        if (items == null ||
            texts?.size != items.size
        ) {
            return emptyList<String>().also { reject(name, "an array of strings") }
        }
        return texts
    }

    fun child(name: String): JsonFieldReader {
        val child = present(name) as? JsonObject ?: JsonObject(emptyMap()).also { reject(name, "an object") }
        return JsonFieldReader(child, problems)
    }

    fun children(name: String): List<JsonFieldReader> {
        val items = (present(name) as? JsonArray)?.items
        val objects = items?.filterIsInstance<JsonObject>()
        if (items == null || objects?.size != items.size) {
            return emptyList<JsonFieldReader>().also { reject(name, "an array of objects") }
        }
        return objects.map { item -> JsonFieldReader(item, problems) }
    }

    private fun present(name: String): JsonValue? {
        val value = json.fields[name]
        if (value == null) reject(name, "present")
        return value
    }

    private fun reject(
        name: String,
        expected: String,
    ) {
        problems += "field \"$name\" must be $expected"
    }
}
