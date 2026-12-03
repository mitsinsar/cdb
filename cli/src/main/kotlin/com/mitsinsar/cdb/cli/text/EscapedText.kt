package com.mitsinsar.cdb.cli.text

private val escapes = mapOf('\\' to "\\\\", '"' to "\\\"", '\t' to "\\t", '\r' to "\\r", '\n' to "\\n")

internal fun quoted(text: String): String = "\"${escaped(text)}\""

internal fun escaped(text: String): String = buildString { text.forEach { char -> append(escapes[char] ?: char) } }
