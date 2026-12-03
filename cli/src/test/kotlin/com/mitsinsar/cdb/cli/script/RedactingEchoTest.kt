package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.step.CapturingEcho
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RedactingEchoTest {
    private val passed = CapturingEcho()
    private val echo = RedactingEcho(passed, SecretRedaction(mapOf("PASSWORD" to "s3cret")))

    @Test
    fun `replaces a secret split across two writes`() {
        echo.echo("typed s3", isError = false)
        echo.echo("cret\n", isError = false)

        assertEquals(listOf("typed \${PASSWORD}"), passed.stdoutLines)
    }

    @Test
    fun `passes each finished line on at once`() {
        echo.echo("first line\nsecond", isError = true)

        assertEquals(listOf("first line"), passed.stderrLines)
    }

    @Test
    fun `passes an unfinished line on when flushed`() {
        echo.echo("waiting for s3cret", isError = true)

        echo.flush()

        assertEquals(listOf("waiting for \${PASSWORD}"), passed.stderrLines)
    }
}
