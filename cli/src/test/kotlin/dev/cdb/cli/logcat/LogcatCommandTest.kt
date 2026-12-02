package dev.cdb.cli.logcat

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.ExitCode
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.launch.defaultLogFile
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.launchrecord.LaunchRecordText
import dev.cdb.cli.launchrecord.sampleRecord
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.ignoreWarning
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.json.JsonObject
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.parseJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.ZoneId

private const val LAUNCH_ID = "launch-1"
private const val UNCAUGHT_HEADER = "Exception in thread \"main\" java.lang.IllegalStateException: boom"
private const val STACK_FRAME = "\tat dev.cdb.sample.MainKt.main(Main.kt:12)"

class LogcatCommandTest {
    @TempDir
    lateinit var home: Path

    private var isAppAlive = true
    private val launched = samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = LAUNCH_ID)

    @Test
    fun `prints a launched app's log`() {
        writeLaunchedApp("cdb-sample: ready\n")

        val result = run(listOf("logcat"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("I cdb-sample: ready\n", result.stdout)
    }

    @Test
    fun `prints json lines`() {
        writeLaunchedApp("cdb-sample: ready\nWARN slow\n")

        val result = run(listOf("logcat", "--json"))

        val parsed =
            result.stdout
                .lines()
                .filter(String::isNotEmpty)
                .map(::parseJson)
        val objects = parsed.map { line -> (line as JsonParseResult.Parsed).value as JsonObject }
        assertEquals(2, objects.size)
        assertTrue(objects.all { line -> line.fields["level"] != null })
    }

    @Test
    fun `filters by level and text`() {
        writeLaunchedApp("INFO cdb-sample: ready\nWARN cdb-sample: slow\nERROR other failure\n")

        val result = run(listOf("logcat", "--level", "warn", "--grep", "cdb-sample"))

        assertEquals("W WARN cdb-sample: slow\n", result.stdout)
    }

    @Test
    fun `keeps only the last lines with tail`() {
        writeLaunchedApp("one\ntwo\nthree\n")

        val result = run(listOf("logcat", "--tail", "2"))

        assertEquals("I two\nI three\n", result.stdout)
    }

    @Test
    fun `prints a dead app's last launch with a note`() {
        val log = home.resolve("old.log")
        Files.writeString(log, "cdb-sample: ready\n")
        LaunchRecordStore(home, ignoreWarning).write(sampleRecord(launchId = LAUNCH_ID).copy(logFile = log.toString()))
        isAppAlive = false

        val result = run(listOf("logcat", "-a", "SampleAppKt"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("I cdb-sample: ready\n", result.stdout)
        assertEquals(LogcatNoteText.notRunning("SampleAppKt", LAUNCH_ID, log.toString()) + "\n", result.stderr)
    }

    @Test
    fun `exits 2 for regex without grep`() {
        val result = run(listOf("logcat", "--regex"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LogcatText.REGEX_NEEDS_GREP), result.stderr)
    }

    @Test
    fun `exits 2 for a negative tail`() {
        val result = run(listOf("logcat", "--tail", "-3"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LogcatText.negativeTail(-3)), result.stderr)
    }

    @Test
    fun `exits 3 when nothing matches`() {
        val result = run(listOf("logcat", "-a", "Foo"))

        assertEquals(ExitCode.NO_APP.value, result.statusCode)
        assertEquals(LaunchRecordText.noAppOrLaunch("Foo", emptyList(), emptyList()) + "\n", result.stderr)
    }

    @Test
    fun `exits one when an expected line is missing`() {
        writeLaunchedApp("cdb-sample: ready\n")

        val result = run(listOf("logcat", "--grep", "Saved", "--expect"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals("", result.stdout)
        assertEquals("No line of the log of SampleAppKt (pid 4812) matches --grep \"Saved\".\n", result.stderr)
    }

    @Test
    fun `exits zero when an expected line is there`() {
        writeLaunchedApp("cdb-sample: ready\nSaved draft\n")

        val result = run(listOf("logcat", "--grep", "Saved", "--expect"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("I Saved draft\n", result.stdout)
    }

    @Test
    fun `judges only the lines left by tail`() {
        writeLaunchedApp("Saved draft\nready\n")

        val result = run(listOf("logcat", "--tail", "0", "--expect"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals("No line of the log of SampleAppKt (pid 4812) matches ${LogcatText.NO_FILTER}.\n", result.stderr)
    }

    @Test
    fun `exits one and prints the lines when none were expected`() {
        writeLaunchedApp("ready\n$UNCAUGHT_HEADER\n$STACK_FRAME\n")

        val result = run(listOf("logcat", "--uncaught", "--expect-none"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(2, result.stdout.lines().count(String::isNotEmpty), result.stdout)
        assertEquals("2 lines of the log of SampleAppKt (pid 4812) match --uncaught.\n", result.stderr)
    }

    @Test
    fun `exits zero when no line was expected and none matched`() {
        writeLaunchedApp("ready\n")

        val result = run(listOf("logcat", "--uncaught", "--expect-none"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("", result.stdout + result.stderr)
    }

    @Test
    fun `refuses expect and expect none together`() {
        writeLaunchedApp("ready\n")

        val result = run(listOf("logcat", "--expect", "--expect-none"))

        assertEquals(ExitCode.BAD_USAGE.value, result.statusCode)
        assertTrue(result.stderr.contains(LogcatText.EXPECTATIONS_CONFLICT), result.stderr)
    }

    @Test
    fun `prints json lines and the message on stderr`() {
        writeLaunchedApp("Saved one\nSaved two\n")

        val result = run(listOf("logcat", "--grep", "Saved", "--expect-none", "--json"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        val parsed =
            result.stdout
                .lines()
                .filter(String::isNotEmpty)
                .map(::parseJson)
        assertTrue(parsed.all { line -> line is JsonParseResult.Parsed }, result.stdout)
        assertEquals(2, parsed.size)
        assertEquals("2 lines of the log of SampleAppKt (pid 4812) match --grep \"Saved\".\n", result.stderr)
    }

    @Test
    fun `still exits zero without the flags when nothing matches`() {
        writeLaunchedApp("ready\n")

        val result = run(listOf("logcat", "--grep", "Saved"))

        assertEquals(ExitCode.DONE.value, result.statusCode)
        assertEquals("", result.stdout + result.stderr)
    }

    private fun writeLaunchedApp(logText: String) {
        writePortFile(home, launched)
        val log = defaultLogFile(home, LAUNCH_ID)
        Files.createDirectories(log.parent)
        Files.writeString(log, logText)
    }

    private fun run(arguments: List<String>): CliktCommandTestResult {
        val directory = allAliveAppDirectory(home)
        val runner =
            CommandRunner(
                RunnerSetup(directory, CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, _, _ -> ClientResult.Refused("connection refused") }
        val setup =
            LogcatSetup(
                runner = runner,
                records = LaunchRecordStore(home, ignoreWarning),
                isAlive = { isAppAlive },
                awaitExit = { _, _ -> !isAppAlive },
                clock = { 0L },
                pause = {},
                zone = ZoneId.of("UTC"),
            )
        val command = CdbCommand().subcommands(LogcatCommand(directory, setup))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
