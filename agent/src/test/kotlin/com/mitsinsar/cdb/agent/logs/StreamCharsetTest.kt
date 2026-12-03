package com.mitsinsar.cdb.agent.logs

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class StreamCharsetTest {
    @Test
    fun `uses the stream's own charset when the JDK has it`() {
        val stream = PrintStream(ByteArrayOutputStream(), true, StandardCharsets.ISO_8859_1)

        val charset = charsetOf(stream, encodingProperty = null)

        assertEquals(StandardCharsets.ISO_8859_1, charset)
    }

    @Test
    fun `uses the encoding property when given`() {
        val charset = charsetFromProperty("ISO-8859-1")

        assertEquals(StandardCharsets.ISO_8859_1, charset)
    }

    @Test
    fun `falls back to the default charset`() {
        val charset = charsetFromProperty(null)

        assertEquals(Charset.defaultCharset(), charset)
    }
}
