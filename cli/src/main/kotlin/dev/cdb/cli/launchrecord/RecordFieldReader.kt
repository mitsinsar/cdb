package dev.cdb.cli.launchrecord

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import kotlin.math.floor

internal class RecordFieldReader(
    private val json: JsonObject,
) {
    var problem: String? = null
        private set

    fun string(name: String): String = (present(name) as? JsonString)?.value ?: "".also { reject(name, "a string") }

    fun nullableString(name: String): String? {
        val value = present(name)
        if (value == JsonNull) return null
        return (value as? JsonString)?.value ?: null.also { reject(name, "a string or null") }
    }

    fun long(name: String): Long {
        val number = (present(name) as? JsonNumber)?.value
        if (number == null || number != floor(number)) return 0L.also { reject(name, "an integer") }
        return number.toLong()
    }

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

    private fun present(name: String): JsonValue? {
        val value = json.fields[name]
        if (value == null) reject(name, "present")
        return value
    }

    private fun reject(
        name: String,
        expected: String,
    ) {
        if (problem == null) problem = "field \"$name\" must be $expected"
    }
}
