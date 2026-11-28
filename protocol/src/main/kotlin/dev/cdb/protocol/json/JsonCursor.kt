package dev.cdb.protocol.json

internal class JsonCursor(
    val text: String,
) {
    class Failure(
        val reason: String,
        val offset: Int,
    ) : RuntimeException(reason)

    var index = 0

    val isAtEnd: Boolean get() = index >= text.length

    fun peek(): Char? = text.getOrNull(index)

    fun next(): Char {
        val char = peek() ?: fail("Unexpected end of input")
        index++
        return char
    }

    fun expect(expected: Char) {
        if (peek() != expected) fail("Expected '$expected'")
        index++
    }

    fun skipWhitespace() {
        while (peek()?.isJsonWhitespace() == true) index++
    }

    fun fail(
        reason: String,
        offset: Int = index,
    ): Nothing = throw Failure(reason, offset)

    private fun Char.isJsonWhitespace() = this == ' ' || this == '\n' || this == '\r' || this == '\t'
}
