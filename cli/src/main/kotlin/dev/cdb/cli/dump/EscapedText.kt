package dev.cdb.cli.dump

internal fun quoted(text: String): String = "\"${escapeLineBreaks(text)}\""

internal fun escapeLineBreaks(text: String): String = text.replace("\r", "\\r").replace("\n", "\\n")
