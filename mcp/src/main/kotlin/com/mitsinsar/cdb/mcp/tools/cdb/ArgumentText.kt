package com.mitsinsar.cdb.mcp.tools.cdb

internal object ArgumentText {
    const val A_STRING = "a string"
    const val A_BOOLEAN = "a boolean"
    const val A_NUMBER_OR_A_STRING = "a number or a string"
    const val AN_ARRAY_OF_STRINGS = "an array of strings"
    const val AN_OBJECT_OF_STRINGS = "an object of string values"
    const val AN_OBJECT_OF_NAMED_STRINGS = "an object of string values with non-empty names"
    const val A_NON_EMPTY_STRING = "a non-empty string"
    const val A_LINK_WITH_A_SCHEME = "a link with a scheme, such as myapp://settings"
    const val A_POINT = "an object with numbers x and y"
    const val AN_ARRAY_OF_POINTS = "an array of objects with numbers x and y"
    const val A_STRING_OR_AN_INTEGER = "a string or an integer"
    const val A_NUMBER_OF_AT_LEAST_ZERO = "a number of at least 0"
    const val EMPTY_TEXT_WITHOUT_CLEAR =
        "\"${ParameterName.TEXT}\" must not be empty. To only clear a field, add \"${ParameterName.CLEAR}\": true."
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

    fun onlyWith(
        names: List<String>,
        action: String,
    ): String = "${quotedNames(names)} ${goesOrGo(names)} with ${actionText(action)} only."

    fun needs(
        action: String,
        names: List<String>,
    ): String = "${actionText(action)} needs ${quotedNames(names)}."

    fun invalidKey(
        position: Int,
        reason: String,
    ): String = "${quoted("${ParameterName.KEYS}[$position]")}: $reason"
}

internal fun quoted(name: String): String = "\"$name\""

private fun quotedNames(names: List<String>): String = names.joinToString(" and ", transform = ::quoted)

private fun goesOrGo(names: List<String>): String {
    if (names.size == 1) return "goes"
    return "go"
}

private fun actionText(action: String): String = "${quoted(ParameterName.ACTION)}: ${quoted(action)}"
