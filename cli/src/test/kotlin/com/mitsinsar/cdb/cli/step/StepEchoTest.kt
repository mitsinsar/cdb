package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.testing.test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private class EchoingCommand : CliktCommand(name = "echoing") {
    override fun run() {
        val echo = echoThrough(this)
        echo.echo("out", isError = false)
        echo.echo("err\n", isError = true)
    }
}

class StepEchoTest {
    @Test
    fun `passes output through the command's own echo without adding a line break`() {
        val result = EchoingCommand().test(emptyList())

        assertEquals("out", result.stdout)
        assertEquals("err\n", result.stderr)
    }

    @Test
    fun `passes errors to the given echo and keeps every line`() {
        val passed = mutableListOf<String>()
        val echo = CapturingEcho { message, _ -> passed += message }

        echo.echo("first\n", isError = false)
        echo.echo("warning\n", isError = true)

        assertEquals(listOf("warning\n"), passed)
        assertEquals(listOf("first"), echo.stdoutLines)
        assertEquals(listOf("warning"), echo.stderrLines)
    }
}
