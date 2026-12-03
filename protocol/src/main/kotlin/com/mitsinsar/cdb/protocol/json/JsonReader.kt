package com.mitsinsar.cdb.protocol.json

internal const val MAX_NESTING_DEPTH = 1_024

internal class JsonReader(
    private val cursor: JsonCursor,
) {
    private val stringReader = JsonStringReader(cursor)
    private val scalarReader = JsonScalarReader(cursor)
    private var depth = 0

    fun readDocument(): ReadOutcome<JsonValue> {
        val value = readValue().valueOrElse { return it }
        cursor.skipWhitespace()
        if (!cursor.isAtEnd) return cursor.failure("Unexpected content after the value")
        return ReadOutcome.Read(value)
    }

    private fun readValue(): ReadOutcome<JsonValue> {
        cursor.skipWhitespace()
        return when (cursor.peek()) {
            '{' -> nested { readObject() }
            '[' -> nested { readArray() }
            '"' -> stringReader.readString().mapRead { JsonString(it) }
            't' -> scalarReader.readLiteral("true", JsonBoolean(true))
            'f' -> scalarReader.readLiteral("false", JsonBoolean(false))
            'n' -> scalarReader.readLiteral("null", JsonNull)
            else -> scalarReader.readNumber()
        }
    }

    private fun nested(readContainer: () -> ReadOutcome<JsonValue>): ReadOutcome<JsonValue> {
        if (depth >= MAX_NESTING_DEPTH) return cursor.failure("Nesting is deeper than $MAX_NESTING_DEPTH levels")
        depth++
        val outcome = readContainer()
        depth--
        return outcome
    }

    private fun readObject(): ReadOutcome<JsonObject> {
        val fields = linkedMapOf<String, JsonValue>()
        cursor.expect('{')?.let { return it }
        readSequence('}') { readMember(fields) }?.let { return it }
        return ReadOutcome.Read(JsonObject(fields))
    }

    private fun readMember(fields: MutableMap<String, JsonValue>): ReadOutcome.Failed? {
        cursor.skipWhitespace()
        val key = stringReader.readString().valueOrElse { return it }
        cursor.skipWhitespace()
        cursor.expect(':')?.let { return it }
        fields[key] = readValue().valueOrElse { return it }
        return null
    }

    private fun readArray(): ReadOutcome<JsonArray> {
        val items = mutableListOf<JsonValue>()
        cursor.expect('[')?.let { return it }
        readSequence(']') { readItem(items) }?.let { return it }
        return ReadOutcome.Read(JsonArray(items))
    }

    private fun readItem(items: MutableList<JsonValue>): ReadOutcome.Failed? {
        items.add(readValue().valueOrElse { return it })
        return null
    }

    private fun readSequence(
        close: Char,
        readEntry: () -> ReadOutcome.Failed?,
    ): ReadOutcome.Failed? {
        cursor.skipWhitespace()
        if (cursor.peek() == close) {
            cursor.index++
            return null
        }
        while (true) {
            readEntry()?.let { return it }
            cursor.skipWhitespace()
            val separator = cursor.next().valueOrElse { return it }
            if (separator == close) return null
            if (separator != ',') return cursor.failure("Expected ',' or '$close'", cursor.index - 1)
        }
    }

    private fun <T, R> ReadOutcome<T>.mapRead(transform: (T) -> R): ReadOutcome<R> =
        ReadOutcome.Read(transform(valueOrElse { return it }))
}
