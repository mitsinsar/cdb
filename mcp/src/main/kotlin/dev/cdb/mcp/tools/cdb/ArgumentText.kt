package dev.cdb.mcp.tools.cdb

internal object ArgumentText {
    const val A_STRING = "a string"
    const val A_BOOLEAN = "a boolean"
    const val AN_ARRAY_OF_STRINGS = "an array of strings"
    const val AN_OBJECT_OF_STRINGS = "an object of string values"
    const val A_POINT = "an object with numbers x and y"
    const val A_STRING_OR_AN_INTEGER = "a string or an integer"
    const val NO_KEYS = "\"${ParameterName.KEYS}\" must list at least one key."

    fun integerOfAtLeast(minimum: Long): String = "an integer of at least $minimum"

    fun integerWithin(range: LongRange): String = "an integer from ${range.first} to ${range.last}"

    fun oneOf(values: List<String>): String = "one of ${values.joinToString(", ")}"

    fun mustBe(
        name: String,
        expected: String,
    ): String = "${quoted(name)} must be $expected."

    fun atMost(
        name: String,
        maximum: Long,
    ): String = "${quoted(name)} must be at most $maximum."

    fun required(name: String): String = "${quoted(name)} is required."

    fun empty(name: String): String = "${quoted(name)} must not be empty."

    fun invalidKey(
        position: Int,
        reason: String,
    ): String = "${quoted("${ParameterName.KEYS}[$position]")}: $reason"
}

private fun quoted(name: String): String = "\"$name\""
