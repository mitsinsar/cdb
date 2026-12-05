package com.mitsinsar.cdb.protocol.text

private val escapes = mapOf('\\' to "\\\\", '"' to "\\\"", '\t' to "\\t", '\r' to "\\r", '\n' to "\\n")

fun escapedForDoubleQuotes(text: String): String =
    buildString {
        text.forEach { char -> append(escapes[char] ?: char) }
    }

fun doubleQuoted(text: String): String = "\"${escapedForDoubleQuotes(text)}\""
