package com.mitsinsar.cdb.protocol.json

internal const val MAX_NESTING_DEPTH = 1_024

internal class JsonReader(
    private val cursor: JsonCursor,
) {
    private val stringReader = JsonStringReader(cursor)
    private val scalarReader = JsonScalarReader(cursor)
    private val openContainers = ArrayDeque<OpenContainer>()

    fun readDocument(): ReadOutcome<JsonValue> {
        val value = readValue().valueOrElse { return it }
        cursor.skipWhitespace()
        if (!cursor.isAtEnd) return cursor.failure("Unexpected content after the value")
        return ReadOutcome.Read(value)
    }

    // Open containers live on a heap stack, not the call stack: recursing costs about 1 KB of thread stack per
    // level, so the nesting limit would overflow the 1 MB threads of x86_64 JVMs.
    private fun readValue(): ReadOutcome<JsonValue> {
        while (true) {
            val start = startValue().valueOrElse { return it }
            if (start !is ValueStart.Complete) continue
            val placement = placeValue(start.value).valueOrElse { return it }
            if (placement is Placement.Document) return ReadOutcome.Read(placement.value)
        }
    }

    private fun startValue(): ReadOutcome<ValueStart> {
        cursor.skipWhitespace()
        return when (cursor.peek()) {
            '{' -> openContainer(OpenContainer.OpenObject())
            '[' -> openContainer(OpenContainer.OpenArray())
            '"' -> stringReader.readString().completeWith { JsonString(it) }
            't' -> scalarReader.readLiteral("true", JsonBoolean(true)).completeWith { it }
            'f' -> scalarReader.readLiteral("false", JsonBoolean(false)).completeWith { it }
            'n' -> scalarReader.readLiteral("null", JsonNull).completeWith { it }
            else -> scalarReader.readNumber().completeWith { it }
        }
    }

    private fun openContainer(container: OpenContainer): ReadOutcome<ValueStart> {
        if (openContainers.size >= MAX_NESTING_DEPTH) {
            return cursor.failure("Nesting is deeper than $MAX_NESTING_DEPTH levels")
        }
        cursor.index++
        cursor.skipWhitespace()
        if (cursor.peek() == container.close) {
            cursor.index++
            return ReadOutcome.Read(ValueStart.Complete(container.toValue()))
        }
        openContainers.addLast(container)
        return startEntry(container) ?: ReadOutcome.Read(ValueStart.Opened)
    }

    private fun placeValue(value: JsonValue): ReadOutcome<Placement> {
        var completed = value
        while (true) {
            val container = openContainers.lastOrNull() ?: return ReadOutcome.Read(Placement.Document(completed))
            container.add(completed)
            cursor.skipWhitespace()
            val separator = cursor.next().valueOrElse { return it }
            if (separator == ',') return startEntry(container) ?: ReadOutcome.Read(Placement.AwaitingEntry)
            if (separator != container.close) {
                return cursor.failure("Expected ',' or '${container.close}'", cursor.index - 1)
            }
            openContainers.removeLast()
            completed = container.toValue()
        }
    }

    private fun startEntry(container: OpenContainer): ReadOutcome.Failed? {
        if (container !is OpenContainer.OpenObject) return null
        cursor.skipWhitespace()
        container.pendingKey = stringReader.readString().valueOrElse { return it }
        cursor.skipWhitespace()
        return cursor.expect(':')
    }

    private fun <T> ReadOutcome<T>.completeWith(toValue: (T) -> JsonValue): ReadOutcome<ValueStart> =
        ReadOutcome.Read(ValueStart.Complete(toValue(valueOrElse { return it })))

    private sealed interface ValueStart {
        data object Opened : ValueStart

        data class Complete(
            val value: JsonValue,
        ) : ValueStart
    }

    private sealed interface Placement {
        data object AwaitingEntry : Placement

        data class Document(
            val value: JsonValue,
        ) : Placement
    }
}
