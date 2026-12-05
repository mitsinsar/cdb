package com.mitsinsar.cdb.agent.input

private val escapes = mapOf('\\' to "\\\\", '"' to "\\\"", '\t' to "\\t", '\r' to "\\r", '\n' to "\\n")

internal fun doubleQuoted(text: String): String =
    buildString {
        append('"')
        text.forEach { char -> append(escapes[char] ?: char) }
        append('"')
    }
