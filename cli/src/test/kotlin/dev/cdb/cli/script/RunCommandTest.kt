package dev.cdb.cli.script

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.gesture.GESTURE_INFO
import dev.cdb.cli.gesture.PointerGestureCommand
import dev.cdb.cli.gesture.TAP_KIND
import dev.cdb.cli.gesture.answered
import dev.cdb.cli.gesture.failed
import dev.cdb.cli.input.TypeCommand
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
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
import dev.cdb.protocol.request.COMMAND_TYPE
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val STEP_DURATION_MS = 1_200L
private const val SECRET = "zebra-secret-42"
private const val MISSPELLED = "Sav"

class RunCommandTest {
    @TempDir
    lateinit var home: Path

    @TempDir
    lateinit var folder: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")
    private val save = sampleNode(name = "Save")
    private val sent = mutableListOf<Pair<String, Command>>()
    private var nowMs = 0L

    @Test
    fun `prints each step's place on stderr and a summary on stdout`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "# Save twice", "tap Save", "", "tap Save --contains")

        val result = run(script)

        val tapped = "Tapped push button \"Save\" at 60.25,40\n"
        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("$script:2  tap Save\n$script:4  tap Save --contains\n", result.stderr)
        assertEquals("$tapped${tapped}Ran 2 steps from $script in 6.0s.\n", result.stdout)
    }

    @Test
    fun `prints the stopped line and exits with the step's code`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "tap $MISSPELLED", "tap Save")

        val result = run(script)

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val stopped =
            "Stopped at $script:2, step 2 of 3: exit 1, the check failed: no match, several matches, or a timeout.\n"
        assertEquals(stopped, result.stderr.lines().last { line -> line.isNotEmpty() } + "\n")
        assertEquals(2, sent.size)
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
        assertEquals(emptyList<Pair<String, Command>>(), sent)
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

        assertEquals(listOf("Notes", "Mail"), sent.map { (app, _) -> app })
    }

    @Test
    fun `prints one json report and exits with the failing step's code`() {
        writePortFile(home, notes)
        val script = script("login.cdb", "tap Save", "tap $MISSPELLED", "tap Save")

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
        val script = script("login.cdb", "tap $MISSPELLED")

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
        assertEquals(emptyList<Pair<String, Command>>(), sent)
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
        val command = CdbCommand().subcommands(RunCommand(RunSetup(::stepTree, ::advanceClock)))
        return command.test(listOf("run", script) + options) { argv -> command.parseWithExitCodes(argv) }
    }

    private fun stepTree(): CliktCommand =
        CdbCommand().subcommands(
            PointerGestureCommand(fakeRunner(), TAP_KIND),
            TypeCommand(fakeRunner()),
            CrashingCommand(),
        )

    private fun advanceClock(): Long {
        val current = nowMs
        nowMs += STEP_DURATION_MS
        return current
    }

    private fun fakeRunner() =
        CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { app, command, _ ->
            if (command !is Command.Info) sent += app.name to command
            answerTo(command)
        }

    private fun answerTo(command: Command): ClientResult =
        when (command) {
            is Command.Tap -> tapAnswer(command)
            is Command.Type -> answered(CommandResult.Typed(sampleNode(name = "Password"), SECRET.length))
            else -> answered(GESTURE_INFO.copy(commands = GESTURE_INFO.commands + COMMAND_TYPE))
        }

    private fun tapAnswer(command: Command.Tap): ClientResult {
        val text = (command.target as? TapTarget.ByText)?.text
        if (text == MISSPELLED) return failed(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT))
        return answered(CommandResult.Tapped(save))
    }
}

private class CrashingCommand : CliktCommand(name = "crash") {
    override fun run(): Unit = error("cdb crashed in this step")
}
