package com.mitsinsar.cdb.protocol.json

internal class JsonCursor(
    val text: String,
) {
    var index = 0

    val isAtEnd: Boolean get() = index >= text.length

    fun peek(): Char? = text.getOrNull(index)

    fun next(): ReadOutcome<Char> {
        val char = peek() ?: return failure("Unexpected end of input")
        index++
        return ReadOutcome.Read(char)
    }

    fun expect(expected: Char): ReadOutcome.Failed? {
        if (peek() != expected) return failure("Expected '$expected'")
        index++
        return null
    }

    fun skipWhitespace() {
        while (peek()?.isJsonWhitespace() == true) index++
    }

    fun failure(
        reason: String,
        offset: Int = index,
    ) = ReadOutcome.Failed(reason, offset)

    private fun Char.isJsonWhitespace() = this == ' ' || this == '\n' || this == '\r' || this == '\t'
}
