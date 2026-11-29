package dev.cdb.mcp.tools.cdb

import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonBoolean
import dev.cdb.protocol.json.JsonNull
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import kotlin.math.abs
import kotlin.math.floor

private const val LARGEST_EXACT_INTEGER = 9.007199254740992E15

internal class ToolArguments(
    private val arguments: JsonObject,
) {
    private var firstProblem: String? = null

    fun string(name: String): String? = read(name, ArgumentText.A_STRING, ::asString)

    fun flag(name: String): Boolean = read(name, ArgumentText.A_BOOLEAN, ::asBoolean) ?: false

    fun int(
        name: String,
        minimum: Int,
    ): Int? =
        read(name, ArgumentText.integerOfAtLeast(minimum.toLong())) { value ->
            asWholeNumber(value)?.takeIf { number -> number in minimum..Int.MAX_VALUE }?.toInt()
        }

    fun long(
        name: String,
        minimum: Long,
    ): Long? =
        read(name, ArgumentText.integerOfAtLeast(minimum)) { value ->
            asWholeNumber(value)?.takeIf { number -> number >= minimum }
        }

    fun stringList(name: String): List<String>? = read(name, ArgumentText.AN_ARRAY_OF_STRINGS, ::asStrings)

    fun stringMap(name: String): Map<String, String>? = read(name, ArgumentText.AN_OBJECT_OF_STRINGS, ::asStringMap)

    fun <T> read(
        name: String,
        expected: String,
        convert: (JsonValue) -> T?,
    ): T? {
        val value = arguments.fields[name]?.takeUnless { field -> field == JsonNull } ?: return null
        return convert(value) ?: null.also { reject(ArgumentText.mustBe(name, expected)) }
    }

    fun reject(problem: String) {
        if (firstProblem == null) firstProblem = problem
    }

    fun <T> requestOf(
        request: T,
        ruleProblem: (T) -> String? = { _ -> null },
    ): ArgumentRead<T> {
        val problem = firstProblem ?: ruleProblem(request)
        if (problem != null) return ArgumentRead.Invalid(problem)
        return ArgumentRead.Read(request)
    }
}

internal fun asString(value: JsonValue): String? = (value as? JsonString)?.value

internal fun asWholeNumber(value: JsonValue): Long? {
    val number = (value as? JsonNumber)?.value ?: return null
    val isWhole = number == floor(number) && abs(number) <= LARGEST_EXACT_INTEGER
    return if (isWhole) number.toLong() else null
}

private fun asBoolean(value: JsonValue): Boolean? = (value as? JsonBoolean)?.value

private fun asStrings(value: JsonValue): List<String>? {
    val items = (value as? JsonArray)?.items ?: return null
    val strings = items.mapNotNull(::asString)
    return strings.takeIf { strings.size == items.size }
}

private fun asStringMap(value: JsonValue): Map<String, String>? {
    val fields = (value as? JsonObject)?.fields ?: return null
    val strings = fields.mapNotNull { (key, field) -> asString(field)?.let { text -> key to text } }.toMap()
    return strings.takeIf { strings.size == fields.size }
}
