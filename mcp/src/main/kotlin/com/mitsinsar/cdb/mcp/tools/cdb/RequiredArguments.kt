package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonValue

internal fun ToolArguments.requiredNonEmptyString(name: String): ArgumentRead<String> =
    lookUp(name, ArgumentText.A_STRING, ::asString)
        .orRequired(name)
        .refusedWhen(ArgumentText.empty(name)) { text -> text.isEmpty() }

internal fun ToolArguments.requiredStringList(name: String): ArgumentRead<List<String>> =
    lookUp(name, ArgumentText.AN_ARRAY_OF_STRINGS, ::asStrings).orRequired(name)

internal fun <T : Any> ToolArguments.requiredValue(
    name: String,
    expected: String,
    convert: (JsonValue) -> T?,
): ArgumentRead<T> = lookUp(name, expected, convert).orRequired(name)

private fun <T : Any> ArgumentRead<T?>.orRequired(name: String): ArgumentRead<T> =
    flatMap { value -> presentOrRequired(value, name) }

private fun <T : Any> presentOrRequired(
    value: T?,
    name: String,
): ArgumentRead<T> {
    if (value == null) return ArgumentRead.Invalid(ArgumentText.required(name))
    return ArgumentRead.Read(value)
}
