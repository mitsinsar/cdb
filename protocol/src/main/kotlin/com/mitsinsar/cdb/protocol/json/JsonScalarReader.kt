package com.mitsinsar.cdb.protocol.json

private val NUMBER_PATTERN = Regex("""-?(0|[1-9]\d*)(\.\d+)?([eE][+-]?\d+)?""")

internal class JsonScalarReader(
    private val cursor: JsonCursor,
) {
    fun readLiteral(
        word: String,
        value: JsonValue,
    ): ReadOutcome<JsonValue> {
        if (!cursor.text.startsWith(word, cursor.index)) return cursor.failure("Expected '$word'")
        cursor.index += word.length
        return ReadOutcome.Read(value)
    }

    fun readNumber(): ReadOutcome<JsonNumber> {
        val match = NUMBER_PATTERN.matchAt(cursor.text, cursor.index) ?: return cursor.failure("Expected a value")
        cursor.index += match.value.length
        return ReadOutcome.Read(JsonNumber(match.value.toDouble()))
    }
}
