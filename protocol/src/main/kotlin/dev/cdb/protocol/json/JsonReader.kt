package dev.cdb.protocol.json

private const val UNICODE_ESCAPE_DIGITS = 4
private const val HEX_RADIX = 16
private val NUMBER_PATTERN = Regex("""-?(0|[1-9]\d*)(\.\d+)?([eE][+-]?\d+)?""")

internal class JsonReader(
    private val cursor: JsonCursor,
) {
    fun readDocument(): JsonValue {
        val value = readValue()
        cursor.skipWhitespace()
        if (!cursor.isAtEnd) cursor.fail("Unexpected content after the value")
        return value
    }

    private fun readValue(): JsonValue {
        cursor.skipWhitespace()
        return when (cursor.peek()) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> JsonString(readString())
            't' -> readLiteral("true", JsonBoolean(true))
            'f' -> readLiteral("false", JsonBoolean(false))
            'n' -> readLiteral("null", JsonNull)
            else -> readNumber()
        }
    }

    private fun readObject(): JsonObject {
        val fields = linkedMapOf<String, JsonValue>()
        cursor.expect('{')
        readSequence('}') {
            cursor.skipWhitespace()
            val key = readString()
            cursor.skipWhitespace()
            cursor.expect(':')
            fields[key] = readValue()
        }
        return JsonObject(fields)
    }

    private fun readArray(): JsonArray {
        val items = mutableListOf<JsonValue>()
        cursor.expect('[')
        readSequence(']') { items.add(readValue()) }
        return JsonArray(items)
    }

    private fun readSequence(
        close: Char,
        readItem: () -> Unit,
    ) {
        cursor.skipWhitespace()
        if (cursor.peek() == close) {
            cursor.index++
            return
        }
        while (true) {
            readItem()
            cursor.skipWhitespace()
            val separator = cursor.next()
            if (separator == close) return
            if (separator != ',') cursor.fail("Expected ',' or '$close'", cursor.index - 1)
        }
    }

    private fun readString(): String {
        cursor.expect('"')
        val builder = StringBuilder()
        while (true) {
            val char = cursor.next()
            if (char == '"') return builder.toString()
            if (char < FIRST_PRINTABLE_CHAR) cursor.fail("Unescaped control character in string", cursor.index - 1)
            builder.append(if (char == '\\') readEscape() else char)
        }
    }

    private fun readEscape(): Char {
        val escape = cursor.next()
        if (escape == 'u') return readUnicodeEscape()
        return when (escape) {
            '"', '\\', '/' -> escape
            'b' -> '\b'
            'f' -> '\u000C'
            'n' -> '\n'
            'r' -> '\r'
            't' -> '\t'
            else -> cursor.fail("Invalid escape '\\$escape'", cursor.index - 1)
        }
    }

    private fun readUnicodeEscape(): Char {
        val end = cursor.index + UNICODE_ESCAPE_DIGITS
        val digits = cursor.text.substring(cursor.index, minOf(end, cursor.text.length))
        val code = digits.toIntOrNull(HEX_RADIX)
        val isHex =
            digits.length == UNICODE_ESCAPE_DIGITS && digits.all { char -> char.digitToIntOrNull(HEX_RADIX) != null }
        if (code == null || !isHex) cursor.fail("Invalid unicode escape")
        cursor.index = end
        return code.toChar()
    }

    private fun readLiteral(
        word: String,
        value: JsonValue,
    ): JsonValue {
        if (!cursor.text.startsWith(word, cursor.index)) cursor.fail("Expected '$word'")
        cursor.index += word.length
        return value
    }

    private fun readNumber(): JsonNumber {
        val match = NUMBER_PATTERN.matchAt(cursor.text, cursor.index) ?: cursor.fail("Expected a value")
        cursor.index += match.value.length
        return JsonNumber(match.value.toDouble())
    }
}
