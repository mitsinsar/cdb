package com.mitsinsar.cdb.agent.logs

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StackTraceTextTest {
    @Test
    fun `caps a long stack trace`() {
        val error = IllegalStateException("x".repeat(STACK_TRACE_MAX_CHARS * 2))

        val text = stackTraceText(error)

        assertEquals(STACK_TRACE_MAX_CHARS, text.length)
    }
}
