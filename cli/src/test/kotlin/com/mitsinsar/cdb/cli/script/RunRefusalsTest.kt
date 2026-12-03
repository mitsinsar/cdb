package com.mitsinsar.cdb.cli.script

import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.step.SentCommand
import com.mitsinsar.cdb.client.writePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class RunRefusalsTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val harness by lazy { RunCommandHarness(home, folder) }

    @Test
    fun `exits two before running anything when a later line is unusable`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap Save", "tap Save", "tap --att 1,2")

        val result = harness.run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals(true, result.stderr.startsWith("$script:3: Usage: cdb tap [<options>] [<text>]\n"))
        assertEquals(emptyList<SentCommand>(), harness.agent.sent)
    }

    @Test
    fun `exits two when the file cannot be read`() {
        val missing = folder.resolve("missing.cdb").toString()

        val result = harness.run(missing)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals("Could not read the script $missing: no such file.\n", result.stderr)
    }

    @Test
    fun `exits two naming the file when it has no steps`() {
        val script = harness.script("empty.cdb", "# later", "")

        val result = harness.run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("$script has no steps: every line is blank or a comment.\n", result.stderr)
    }

    @Test
    fun `exits two naming the line and column of an unclosed quote`() {
        val script = harness.script("login.cdb", "tap Save", "", "", "wait \"Welcome, Ada")

        val result = harness.run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("$script:4: the quote opened at column 6 is never closed.\n", result.stderr)
    }

    @Test
    fun `exits two naming the line and column of an unclosed variable`() {
        val script = harness.script("login.cdb", "tap Save", "", "", "type \${EMAIL --into Email")

        val result = harness.run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("$script:4:6: \${ is not closed; write \\\${ for a literal \${.\n", result.stderr)
    }

    @Test
    fun `exits two before any step when a value is missing`() {
        writePortFile(home, NOTES)
        val script = harness.script("login.cdb", "tap Save", "", "", "type \${EMAIL} --into Email")

        val result = harness.run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        val refusal = "$script:4: \${EMAIL} has no value. Pass --var EMAIL=… or set the environment variable EMAIL.\n"
        assertEquals(refusal, result.stderr)
        assertEquals(emptyList<SentCommand>(), harness.agent.sent)
    }
}
