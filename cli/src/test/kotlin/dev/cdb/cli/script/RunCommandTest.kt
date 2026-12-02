package dev.cdb.cli.script

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.ExitCode
import dev.cdb.cli.gesture.PointerGestureCommand
import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.cli.input.TypeCommand
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.cli.step.FakeStepAgent
import dev.cdb.cli.step.MISSPELLED_SAVE
import dev.cdb.cli.step.NAMED_AFTER_TEXT_START
import dev.cdb.cli.step.SentCommand
import dev.cdb.cli.step.TAPPED_SAVE
import dev.cdb.cli.step.UNKNOWN_TEXT_START
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.json.JsonArray
import dev.cdb.protocol.json.JsonNumber
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonString
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.parseJson
import dev.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val STEP_DURATION_MS = 1_200L
private const val SECRET = "zebra-secret-42"
private const val SHOWN_SECRET = "${NAMED_AFTER_TEXT_START}zebra-41"
private const val UNKNOWN_SECRET = "${UNKNOWN_TEXT_START}zebra-43"

class RunCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val agent by lazy { FakeStepAgent(home) }
    private var nowMs = 0L
    private var environment = emptyMap<String, String>()

    @Test
    fun `prints each step's place on stderr and a summary on stdout`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "# Save twice", "tap Save", "", "tap Save --contains")

        val result = run(script)

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:2  tap Save\n$script:4  tap Save --contains\n", result.stderr)
        assertEquals("$TAPPED_SAVE${TAPPED_SAVE}Ran 2 steps from $script in 6.0s.\n", result.stdout)
    }

    @Test
    fun `prints the stopped line and exits with the step's code`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "tap $MISSPELLED_SAVE", "tap Save")

        val result = run(script)

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val stopped =
            "Stopped at $script:2, step 2 of 3: exit 1, the check failed: no match, several matches, or a timeout.\n"
        assertEquals(stopped, result.stderr.lines().last { line -> line.isNotEmpty() } + "\n")
        assertEquals(2, agent.sent.size)
    }

    @Test
    fun `names cdb's own error in the stopped line when a step crashes cdb`() {
        val script = script("login.cdb", "crash")

        val result = run(script)

        assertEquals(ExitCode.AGENT_ERROR.value, result.statusCode)
        val stopped =
            "Stopped at $script:1, step 1 of 1: exit 4, " +
                "the cdb agent in the app, or cdb inside run or shell, hit an internal error.\n"
        assertEquals(stopped, result.stderr.lines().last { line -> line.isNotEmpty() } + "\n")
    }

    @Test
    fun `exits two before running anything when a later line is unusable`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "tap Save", "tap --att 1,2")

        val result = run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals(true, result.stderr.startsWith("$script:3: Usage: cdb tap [<options>] [<text>]\n"))
        assertEquals(emptyList<SentCommand>(), agent.sent)
    }

    @Test
    fun `exits two when the file cannot be read`() {
        val missing = folder.resolve("missing.cdb").toString()

        val result = run(missing)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals("Could not read the script $missing: no such file.\n", result.stderr)
    }

    @Test
    fun `exits two naming the file when it has no steps`() {
        val script = script("empty.cdb", "# later", "")

        val result = run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("$script has no steps: every line is blank or a comment.\n", result.stderr)
    }

    @Test
    fun `exits two naming the line and column of an unclosed quote`() {
        val script = script("login.cdb", "tap Save", "", "", "wait \"Welcome, Ada")

        val result = run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("$script:4: the quote opened at column 6 is never closed.\n", result.stderr)
    }

    @Test
    fun `exits two naming the line and column of an unclosed variable`() {
        val script = script("login.cdb", "tap Save", "", "", "type \${EMAIL --into Email")

        val result = run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("$script:4:6: \${ is not closed; write \\\${ for a literal \${.\n", result.stderr)
    }

    @Test
    fun `hides the typed text in the step's place`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "type $SECRET --into Password")

        val result = run(script)

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:1  type (text hidden)\n", result.stderr)
        assertFalse(result.stdout.contains(SECRET), result.stdout)
    }

    @Test
    fun `lets a step's own app win over run's`() {
        writePortFile(home, notes)
        writePortFile(home, mail)
        val script = script("login.cdb", "tap Save", "tap Save -a Mail")

        run(script, "-a", "Notes")

        assertEquals(listOf("Notes", "Mail"), agent.sent.map { sent -> sent.app })
    }

    @Test
    fun `prints one json report and exits with the failing step's code`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "tap $MISSPELLED_SAVE", "tap Save")

        val result = run(script, "--json")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val report = assertInstanceOf(JsonParseResult.Parsed::class.java, parseJson(result.stdout.trimEnd())).value
        val fields = assertInstanceOf(JsonObject::class.java, report).fields
        assertEquals(1, result.stdout.lines().count { line -> line.isNotEmpty() })
        assertEquals(listOf(1, 2), stepLines(fields))
        assertEquals(JsonNumber(1.0), fields["exitCode"])
    }

    @Test
    fun `passes a step's stderr through and into the report`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap $MISSPELLED_SAVE")

        val result = run(script, "--json")

        val stepError = result.stderr.trimEnd()
        assertTrue(stepError.startsWith("No element"), result.stderr)
        assertTrue(result.stdout.contains(""""stderr":[${JsonString(stepError).toJsonText()}]"""), result.stdout)
    }

    @Test
    fun `prints nothing on stdout when a line is unusable`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "tap --att 1,2")

        val result = run(script, "--json")

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals(emptyList<SentCommand>(), agent.sent)
    }

    @Test
    fun `runs steps with variables`() {
        writePortFile(home, notes)
        environment = mapOf("OPTION" to "--contains")
        val script = script("login.cdb", "tap \${BUTTON} \${OPTION}")

        val result = run(script, "--var", "BUTTON=Save")

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:1  tap Save --contains\n", result.stderr)
        assertEquals(1, agent.sent.size)
    }

    @Test
    fun `exits two before any step when a value is missing`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "", "", "type \${EMAIL} --into Email")

        val result = run(script)

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        val refusal = "$script:4: \${EMAIL} has no value. Pass --var EMAIL=… or set the environment variable EMAIL.\n"
        assertEquals(refusal, result.stderr)
        assertEquals(emptyList<SentCommand>(), agent.sent)
    }

    @Test
    fun `never prints a secret in text mode`() {
        writePortFile(home, notes)
        environment = mapOf("SHOWN" to SHOWN_SECRET, "UNKNOWN" to UNKNOWN_SECRET)
        val script = script("login.cdb", "tap \${SHOWN}", "tap \${UNKNOWN}")

        val result = run(script, "--secret", "SHOWN", "--secret", "UNKNOWN")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertSecretsAbsent(result.stdout + result.stderr)
        assertTrue(result.stdout.contains("\${SHOWN}"), result.stdout)
        assertTrue(result.stderr.contains("\${UNKNOWN}"), result.stderr)
    }

    @Test
    fun `never puts a secret in the json report`() {
        writePortFile(home, notes)
        environment = mapOf("SHOWN" to SHOWN_SECRET, "UNKNOWN" to UNKNOWN_SECRET)
        val script = script("login.cdb", "tap \${SHOWN}", "tap \${UNKNOWN}")

        val result = run(script, "--secret", "SHOWN", "--secret", "UNKNOWN", "--json")

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertSecretsAbsent(result.stdout + result.stderr)
        assertTrue(result.stdout.contains("\"step\":\"tap \${UNKNOWN}\""), result.stdout)
    }

    private fun assertSecretsAbsent(output: String) {
        assertFalse(output.contains(SHOWN_SECRET), output)
        assertFalse(output.contains(UNKNOWN_SECRET), output)
    }

    private fun stepLines(fields: Map<String, JsonValue>): List<Int> {
        val steps = assertInstanceOf(JsonArray::class.java, fields["steps"]).items
        return steps.map { step ->
            val line = assertInstanceOf(JsonObject::class.java, step).fields["line"]
            assertInstanceOf(JsonNumber::class.java, line).value.toInt()
        }
    }

    private fun script(
        name: String,
        vararg lines: String,
    ): String {
        val path = folder.resolve(name)
        path.toFile().writeText(lines.joinToString("\n", postfix = "\n"), Charsets.UTF_8)
        return path.toString()
    }

    private fun run(
        script: String,
        vararg options: String,
    ): CliktCommandTestResult {
        val setup = RunSetup(::stepTree, ::advanceClock) { name -> environment[name] }
        val command = CdbCommand().subcommands(RunCommand(setup))
        return command.test(listOf("run", script) + options) { argv -> command.parseWithExitCodes(argv) }
    }

    private fun stepTree(): CliktCommand =
        CdbCommand().subcommands(
            PointerGestureCommand(agent.runner(), TAP_KIND),
            TypeCommand(agent.runner()),
            CrashingCommand(),
        )

    private fun advanceClock(): Long {
        val current = nowMs
        nowMs += STEP_DURATION_MS
        return current
    }
}

private class CrashingCommand : CliktCommand(name = "crash") {
    override fun run(): Unit = error("cdb crashed in this step")
}
