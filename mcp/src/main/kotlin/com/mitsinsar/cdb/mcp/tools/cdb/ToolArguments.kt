package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonArray
import com.mitsinsar.cdb.protocol.json.JsonBoolean
import com.mitsinsar.cdb.protocol.json.JsonNull
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.JsonValue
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
    ): Int? {
        val number = long(name, minimum.toLong()) ?: return null
        if (number > Int.MAX_VALUE) return null.also { record(ArgumentText.atMost(name, Int.MAX_VALUE.toLong())) }
        return number.toInt()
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
    ): T? =
        when (val looked = lookUp(name, expected, convert)) {
            is ArgumentRead.Read -> looked.value
            is ArgumentRead.Invalid -> null.also { record(looked.message) }
        }

    fun <T> lookUp(
        name: String,
        expected: String,
        convert: (JsonValue) -> T?,
    ): ArgumentRead<T?> {
        val value = arguments.fields[name]?.takeUnless { field -> field == JsonNull } ?: return ArgumentRead.Read(null)
        val converted = convert(value) ?: return ArgumentRead.Invalid(ArgumentText.mustBe(name, expected))
        return ArgumentRead.Read(converted)
    }

    fun <T> checked(read: ArgumentRead<T>): ArgumentRead<T> {
        val problem = firstProblem ?: return read
        return ArgumentRead.Invalid(problem)
    }

    private fun record(problem: String) {
        if (firstProblem == null) firstProblem = problem
    }
}

internal fun <T> ToolArguments.requestOf(request: T): ArgumentRead<T> = checked(ArgumentRead.Read(request))

internal fun ToolArguments.nonEmptyString(name: String): String? =
    read(name, ArgumentText.A_NON_EMPTY_STRING, ::asNonEmptyString)

internal fun asString(value: JsonValue): String? = (value as? JsonString)?.value

internal fun asNonEmptyString(value: JsonValue): String? = asString(value)?.takeIf(String::isNotEmpty)

internal fun asWholeNumber(value: JsonValue): Long? {
    val number = (value as? JsonNumber)?.value ?: return null
    val isWhole = number == floor(number) && abs(number) <= LARGEST_EXACT_INTEGER
    return if (isWhole) number.toLong() else null
}

internal fun asNumber(value: JsonValue): Double? = (value as? JsonNumber)?.value

private fun asBoolean(value: JsonValue): Boolean? = (value as? JsonBoolean)?.value

internal fun asStrings(value: JsonValue): List<String>? {
    val items = (value as? JsonArray)?.items ?: return null
    val strings = items.mapNotNull(::asString)
    return strings.takeIf { strings.size == items.size }
}

internal fun asStringMap(value: JsonValue): Map<String, String>? {
    val fields = (value as? JsonObject)?.fields ?: return null
    val strings = fields.mapNotNull { (key, field) -> asString(field)?.let { text -> key to text } }.toMap()
    return strings.takeIf { strings.size == fields.size }
}
