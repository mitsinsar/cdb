package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.client.allAliveAppDirectory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class UsageErrorsTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `exits two on an unknown option`() {
        val result = run(listOf("dump", "--bogus"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("no such option --bogus"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `shows the command's usage when several usage errors occur`() {
        val result = run(listOf("tap", "--bogus", "Settings", "extra"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.startsWith("Usage: cdb tap"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when an option has no value`() {
        val result = run(listOf("dump", "-w"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains("option -w requires a value"), "Stderr: ${result.stderr}")
    }

    @Test
    fun `exits two when no command is given`() {
        val result = run(emptyList())

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
    }

    @Test
    fun `exits zero when help is asked`() {
        val result = run(listOf("dump", "--help"))

        assertEquals(ExitCode.DONE.value, result.statusCode)
    }

    @Test
    fun `lists every exit code in the root help`() {
        val result = run(listOf("--help"))

        val listed = ExitCode.entries.filter { code -> result.stdout.contains(ExitCodeText.line(code)) }
        assertEquals(ExitCode.entries, listed, "Help: ${result.stdout}")
    }

    private fun run(arguments: List<String>) =
        cdbCommand(allAliveAppDirectory(home)).let { command ->
            command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
        }
}
