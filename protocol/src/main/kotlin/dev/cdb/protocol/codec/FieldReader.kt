package dev.cdb.protocol.codec

import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonValue

internal class FieldReader(
    private val json: JsonObject,
    private val path: String,
    private val rejection: Rejection,
) {
    fun <T> required(
        name: String,
        expected: String,
        convert: (JsonValue) -> T?,
    ): T? {
        val value = present(name)
        if (value == null) {
            reject(name, "is missing")
            return null
        }
        return convert(value) ?: null.also { reject(name, "must be $expected") }
    }

    fun <T> optional(
        name: String,
        expected: String,
        convert: (JsonValue) -> T?,
    ): T? {
        val value = present(name) ?: return null
        return convert(value) ?: null.also { reject(name, "must be $expected") }
    }

    fun reject(
        name: String,
        problem: String,
    ) {
        rejection.record("field \"${qualified(name)}\" $problem")
    }

    fun nested(
        name: String,
        json: JsonObject,
    ): FieldReader = FieldReader(json, qualified(name), rejection)

    private fun present(name: String): JsonValue? = json.fields[name]?.takeUnless { value -> value == JsonNull }

    private fun qualified(name: String): String = if (path.isEmpty()) name else "$path.$name"
}
