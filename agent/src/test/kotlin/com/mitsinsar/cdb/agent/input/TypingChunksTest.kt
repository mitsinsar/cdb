package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.MAX_TYPED_UNITS_PER_STEP
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val EMOJI = "😀"

class TypingChunksTest {
    @Test
    fun `keeps a surrogate pair in one chunk when it would end a chunk`() {
        val text = "a".repeat(MAX_TYPED_UNITS_PER_STEP - 1) + EMOJI + "b"

        val chunks = typingChunks(text, MAX_TYPED_UNITS_PER_STEP)

        assertEquals(listOf("a".repeat(MAX_TYPED_UNITS_PER_STEP - 1), EMOJI + "b"), chunks)
    }

    @Test
    fun `cuts a plain text into chunks of the given size`() {
        val chunks = typingChunks("abcde", maxUnits = 2)

        assertEquals(listOf("ab", "cd", "e"), chunks)
    }
}
