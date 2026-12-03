package com.mitsinsar.cdb.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ThrowableTextTest {
    @Test
    fun `names the class and message`() {
        val text = throwableText(IllegalStateException("broken on purpose"))

        assertEquals("java.lang.IllegalStateException: broken on purpose", text)
    }

    @Test
    fun `names only the class without a message`() {
        val text = throwableText(IllegalStateException())

        assertEquals("java.lang.IllegalStateException", text)
    }
}
