package com.mitsinsar.cdb.protocol.json

internal const val FIRST_PRINTABLE_CHAR = ' '
internal const val MAX_EXACT_INTEGER = 9.007199254740992E15

fun JsonValue.toJsonText(): String = buildString { appendJson(this@toJsonText) }

private fun StringBuilder.appendJson(value: JsonValue) {
    when (value) {
        is JsonObject -> appendObject(value)
        is JsonArray -> appendArray(value)
        is JsonString -> appendQuoted(value.value)
        is JsonNumber -> append(value.toNumberText())
        is JsonBoolean -> append(value.value)
        JsonNull -> append("null")
    }
}

private fun StringBuilder.appendObject(value: JsonObject) {
    append('{')
    value.fields.entries.forEachIndexed { index, (key, field) ->
        if (index > 0) append(',')
        appendQuoted(key)
        append(':')
        appendJson(field)
    }
    append('}')
}

private fun StringBuilder.appendArray(value: JsonArray) {
    append('[')
    value.items.forEachIndexed { index, item ->
        if (index > 0) append(',')
        appendJson(item)
    }
    append(']')
}

private fun StringBuilder.appendQuoted(text: String) {
    append('"')
    text.forEach { char -> appendEscaped(char) }
    append('"')
}

private fun StringBuilder.appendEscaped(char: Char) {
    when {
        char == '"' -> append("\\\"")
        char == '\\' -> append("\\\\")
        char == '\n' -> append("\\n")
        char == '\r' -> append("\\r")
        char == '\t' -> append("\\t")
        char < FIRST_PRINTABLE_CHAR -> append("\\u%04x".format(char.code))
        else -> append(char)
    }
}

private fun JsonNumber.toNumberText(): String =
    when {
        !value.isFinite() -> "null"
        value == Math.rint(value) && Math.abs(value) < MAX_EXACT_INTEGER -> value.toLong().toString()
        else -> value.toString()
    }
