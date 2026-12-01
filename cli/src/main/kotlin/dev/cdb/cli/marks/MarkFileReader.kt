package dev.cdb.cli.marks

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import kotlin.math.floor

internal class MarkFileReader private constructor(
    private val json: JsonObject,
    private val problems: MutableList<String>,
) {
    constructor(json: JsonObject) : this(json, mutableListOf())

    val problem: String? get() = problems.firstOrNull()

    fun string(name: String): String = (present(name) as? JsonString)?.value ?: "".also { reject(name, "a string") }

    fun optionalString(name: String): String? {
        val value = json.fields[name]
        if (value == null || value == JsonNull) return null
        return (value as? JsonString)?.value ?: null.also { reject(name, "a string or null") }
    }

    fun long(name: String): Long {
        val number = (present(name) as? JsonNumber)?.value
        if (number == null || number != floor(number)) return 0L.also { reject(name, "an integer") }
        return number.toLong()
    }

    fun double(name: String): Double = (present(name) as? JsonNumber)?.value ?: 0.0.also { reject(name, "a number") }

    fun child(name: String): MarkFileReader {
        val child = present(name) as? JsonObject ?: JsonObject(emptyMap()).also { reject(name, "an object") }
        return MarkFileReader(child, problems)
    }

    fun children(name: String): List<MarkFileReader> {
        val items = (present(name) as? JsonArray)?.items
        val objects = items?.filterIsInstance<JsonObject>()
        if (objects == null ||
            objects.size != items.size
        ) {
            return emptyList<MarkFileReader>().also { reject(name, "an array of objects") }
        }
        return objects.map { item -> MarkFileReader(item, problems) }
    }

    private fun present(name: String): JsonValue? = json.fields[name]

    private fun reject(
        name: String,
        expected: String,
    ) {
        problems += "field \"$name\" must be $expected"
    }
}
