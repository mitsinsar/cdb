package com.mitsinsar.cdb.protocol.json

private const val UNICODE_ESCAPE_DIGITS = 4
private const val HEX_RADIX = 16
private val SIMPLE_ESCAPES =
    mapOf(
        '"' to '"',
        '\\' to '\\',
        '/' to '/',
        'b' to '\b',
        'f' to '\u000C',
        'n' to '\n',
        'r' to '\r',
        't' to '\t',
    )

internal class JsonStringReader(
    private val cursor: JsonCursor,
) {
    fun readString(): ReadOutcome<String> {
        cursor.expect('"')?.let { return it }
        val builder = StringBuilder()
        while (true) {
            val char = readStringChar().valueOrElse { return it }
            if (char == null) return ReadOutcome.Read(builder.toString())
            builder.append(char)
        }
    }

    private fun readStringChar(): ReadOutcome<Char?> {
        val char = cursor.next().valueOrElse { return it }
        if (char == '"') return ReadOutcome.Read(null)
        if (char <
            FIRST_PRINTABLE_CHAR
        ) {
            return cursor.failure("Unescaped control character in string", cursor.index - 1)
        }
        if (char != '\\') return ReadOutcome.Read(char)
        return readEscape()
    }

    private fun readEscape(): ReadOutcome<Char> {
        val escape = cursor.next().valueOrElse { return it }
        if (escape == 'u') return readUnicodeEscape()
        val decoded = SIMPLE_ESCAPES[escape] ?: return cursor.failure("Invalid escape '\\$escape'", cursor.index - 1)
        return ReadOutcome.Read(decoded)
    }

    private fun readUnicodeEscape(): ReadOutcome<Char> {
        val end = cursor.index + UNICODE_ESCAPE_DIGITS
        val digits = cursor.text.substring(cursor.index, minOf(end, cursor.text.length))
        val isHex =
            digits.length == UNICODE_ESCAPE_DIGITS && digits.all { char -> char.digitToIntOrNull(HEX_RADIX) != null }
        if (!isHex) return cursor.failure("Invalid unicode escape")
        cursor.index = end
        return ReadOutcome.Read(digits.toInt(HEX_RADIX).toChar())
    }
}
