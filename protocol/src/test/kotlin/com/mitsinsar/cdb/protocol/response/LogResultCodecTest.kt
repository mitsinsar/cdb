package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class LogResultCodecTest {
    private val fullEntry =
        LogEntry(
            seq = 4L,
            time = "2026-12-01T10:00:00.123Z",
            source = LogSource.JUL,
            level = LogLevel.WARN,
            thread = "main",
            logger = "app.Main",
            message = "disk almost full",
            stackTrace = "java.io.IOException\n\tat app.Main.run",
        )

    private fun batchOf(vararg entries: LogEntry) =
        CommandResult.LogBatch(
            entries = entries.toList(),
            hasMore = true,
            captureStartedAt = "2026-12-01T09:59:00Z",
            isNewCapture = false,
        )

    private fun assertRoundTrips(result: CommandResult) {
        val response = Response(id = 3L, outcome = Response.Outcome.Success(result))

        assertEquals(DecodeResult.Decoded(response), ResponseCodec.decode(ResponseCodec.encode(response)))
    }

    @Test
    fun `round trips a batch with every field`() {
        assertRoundTrips(batchOf(fullEntry))
    }

    @Test
    fun `leaves out the level logger and stack trace when null`() {
        val entry = fullEntry.copy(level = null, logger = null, stackTrace = null)

        val encoded = CommandResultCodec.encode(batchOf(entry))

        assertFalse(encoded.contains("\"level\""))
        assertFalse(encoded.contains("\"logger\""))
        assertFalse(encoded.contains("\"stackTrace\""))
        assertRoundTrips(batchOf(entry))
    }

    @Test
    fun `reads an unknown source and level as unknown`() {
        val text =
            """{"kind":"logs","entries":[{"seq":1,"time":"t","source":"syslog","level":"fatal","thread":"main",""" +
                """"message":"m"}],"hasMore":false,"captureStartedAt":"t","isNewCapture":true}"""

        val decoded = CommandResultCodec.decode(text) as DecodeResult.Decoded
        val entry = (decoded.value as CommandResult.LogBatch).entries.single()

        assertEquals(LogSource.UNKNOWN, entry.source)
        assertEquals(LogLevel.UNKNOWN, entry.level)
    }

    @Test
    fun `round trips an empty batch`() {
        assertRoundTrips(batchOf())
    }
}
