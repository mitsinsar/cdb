package dev.cdb.mcp.tools.cdb

internal object ArgumentText {
    const val A_STRING = "a string"
    const val A_BOOLEAN = "a boolean"
    const val AN_ARRAY_OF_STRINGS = "an array of strings"
    const val AN_OBJECT_OF_STRINGS = "an object of string values"
    const val A_POINT = "an object with numbers x and y"
    const val A_STRING_OR_AN_INTEGER = "a string or an integer"
    const val NO_KEYS = "\"${ParameterName.KEYS}\" must list at least one key."
    const val INDEX_WITH_AT =
        "\"${ParameterName.INDEX}\" picks among matching elements, so it does not go with \"${ParameterName.AT}\"."
    const val WAIT_NEEDS_ONE_TARGET =
        "Give exactly one of \"${ParameterName.TEXT}\" and \"${ParameterName.TAG}\", or \"${ParameterName.IDLE}\"."
    const val IDLE_TAKES_NO_SELECTOR =
        "\"${ParameterName.IDLE}\" waits for the whole app, so it takes no \"${ParameterName.TEXT}\", " +
            "\"${ParameterName.TAG}\", \"${ParameterName.CONTAINS}\" or \"${ParameterName.INDEX}\"."
    const val GONE_TAKES_NO_INDEX =
        "\"${ParameterName.GONE}\" waits until no element matches at all, so it takes no \"${ParameterName.INDEX}\"."
    const val FORCE_WITH_TIMEOUT =
        "\"${ParameterName.FORCE}\" stops the app at once without asking it to quit, " +
            "so it takes no \"${ParameterName.TIMEOUT_MS}\"."
    const val ALL_WITH_APP = "\"${ParameterName.ALL}\" stops every app, so it takes no \"${ParameterName.APP}\"."
    const val LAUNCH_NEEDS_ONE_TARGET =
        "Give exactly one of \"${ParameterName.JAR}\", \"${ParameterName.CLASSPATH}\" with " +
            "\"${ParameterName.MAIN}\", or \"${ParameterName.COMMAND}\"."
    const val CLASSPATH_WITH_MAIN =
        "\"${ParameterName.CLASSPATH}\" and \"${ParameterName.MAIN}\" go together; give both."
    const val ARGS_NEED_JAR_OR_MAIN =
        "\"${ParameterName.ARGS}\" only goes with \"${ParameterName.JAR}\" or " +
            "\"${ParameterName.CLASSPATH}\" and \"${ParameterName.MAIN}\"."

    fun integerOfAtLeast(minimum: Long): String = "an integer of at least $minimum"

    fun oneOf(values: List<String>): String = "one of ${values.joinToString(", ")}"

    fun mustBe(
        name: String,
        expected: String,
    ): String = "${quoted(name)} must be $expected."

    fun required(name: String): String = "${quoted(name)} is required."

    fun empty(name: String): String = "${quoted(name)} must not be empty."

    fun exactlyOne(names: List<String>): String = "Give exactly one of ${listed(names, "and")}."

    fun atMostOne(names: List<String>): String = "Give at most one of ${listed(names, "and")}."

    fun containsNeedsText(textName: String): String =
        "${quoted(ParameterName.CONTAINS)} matches ${quoted(textName)}, so it needs ${quoted(textName)}."

    fun indexNeedsElement(
        textName: String,
        tagName: String,
    ): String =
        "${quoted(ParameterName.INDEX)} picks among elements that match ${quoted(textName)} or ${quoted(tagName)}, " +
            "so it needs one of them."

    fun invalidKey(
        position: Int,
        reason: String,
    ): String = "${quoted("${ParameterName.KEYS}[$position]")}: $reason"
}

private fun quoted(name: String): String = "\"$name\""

private fun listed(
    names: List<String>,
    lastJoin: String,
): String {
    val quotedNames = names.map(::quoted)
    if (quotedNames.size == 1) return quotedNames.single()
    return quotedNames.dropLast(1).joinToString(", ") + " $lastJoin " + quotedNames.last()
}
