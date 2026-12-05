package com.mitsinsar.cdb.cli.logcat

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.launch.defaultLogFile
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordText
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.ignoreWarning
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.parseJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.ZoneId

private const val LAUNCH_ID = "launch-1"
private const val UNCAUGHT_HEADER = "Exception in thread \"main\" java.lang.IllegalStateException: boom"
private const val STACK_FRAME = "\tat com.mitsinsar.cdb.sample.MainKt.main(Main.kt:12)"

class LogcatCommandTest {
    @TempDir
    lateinit var home: Path

    private var isAppAlive = true
    private var nowMs = 0L
    private var pauseCount = 0
    private var onPause: (Int) -> Unit = {}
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
        val expected = "No line of the log of SampleAppKt (pid 4812) matches ${LogExpectationText.NO_FILTER}.\n"
        assertEquals(expected, result.stderr)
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

    @Test
    fun `stops following at the first expected line and exits zero`() {
        writeLaunchedApp("ready\n")
        onPause = { count -> if (count == 2) appendToLog("Saved draft\nSaved again\n") }

        val result = run(listOf("logcat", "--grep", "Saved", "--follow", "--expect"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("I Saved draft\n", result.stdout)
        assertEquals(2, pauseCount)
    }

    @Test
    fun `exits one when no expected line comes within the timeout`() {
        writeLaunchedApp("ready\n")

        val result = run(listOf("logcat", "--grep", "Saved", "--follow", "--timeout", "5s", "--expect"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(
            "No line of the log of SampleAppKt (pid 4812) matched --grep \"Saved\" within 5s.\n",
            result.stderr,
        )
    }

    @Test
    fun `exits one when the app exits before an expected line`() {
        writeLaunchedApp("ready\n")
        onPause = { isAppAlive = false }

        val result = run(listOf("logcat", "--grep", "Saved", "--follow", "--expect"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(
            "SampleAppKt (pid 4812) exited.\n" +
                "SampleAppKt (pid 4812) exited before a line matching --grep \"Saved\" was logged.\n",
            result.stderr,
        )
    }

    @Test
    fun `stops following at the first line that was not expected and exits one`() {
        writeLaunchedApp("ready\n")
        onPause = { count -> if (count == 3) appendToLog("$UNCAUGHT_HEADER\n") }

        val result = run(listOf("logcat", "--uncaught", "--follow", "--expect-none"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(3, pauseCount)
        assertEquals("A line of the log of SampleAppKt (pid 4812) matches --uncaught.\n", result.stderr)
    }

    @Test
    fun `prints the whole stack trace of the first line that was not expected`() {
        writeLaunchedApp("ready\n")
        onPause = { count -> if (count == 1) appendToLog("$UNCAUGHT_HEADER\n$STACK_FRAME\n$UNCAUGHT_HEADER\n") }

        val result = run(listOf("logcat", "--uncaught", "--follow", "--expect-none"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(2, result.stdout.lines().count(String::isNotEmpty), result.stdout)
        assertTrue(result.stdout.contains("Main.kt:12"), result.stdout)
    }

    @Test
    fun `says the app exited when its last line was not expected`() {
        writeLaunchedApp("ready\n")
        onPause = { count ->
            if (count == 1) appendToLog("$UNCAUGHT_HEADER\n")
            isAppAlive = count < 1
        }

        val result = run(listOf("logcat", "--uncaught", "--follow", "--expect-none"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(
            "SampleAppKt (pid 4812) exited.\nA line of the log of SampleAppKt (pid 4812) matches --uncaught.\n",
            result.stderr,
        )
    }

    @Test
    fun `exits zero when no unexpected line comes within the timeout`() {
        writeLaunchedApp("ready\n")

        val result = run(listOf("logcat", "--uncaught", "--follow", "--timeout", "2s", "--expect-none"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals(2_000L, nowMs)
    }

    @Test
    fun `exits zero when the app exits without an unexpected line`() {
        writeLaunchedApp("ready\n")
        onPause = { isAppAlive = false }

        val result = run(listOf("logcat", "--uncaught", "--follow", "--expect-none"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("SampleAppKt (pid 4812) exited.\n", result.stderr)
    }

    @Test
    fun `does not follow when the first batch already has the expected line`() {
        writeLaunchedApp("Saved draft\n")

        val result = run(listOf("logcat", "--grep", "Saved", "--follow", "--expect"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals(0, pauseCount)
    }

    @Test
    fun `does not follow when the first batch already has a line that was not expected`() {
        writeLaunchedApp("$UNCAUGHT_HEADER\n")

        val result = run(listOf("logcat", "--uncaught", "--follow", "--expect-none"))

        assertEquals(ExitCode.CHECK_FAILED.value, result.statusCode)
        assertEquals(0, pauseCount)
        assertEquals("1 line of the log of SampleAppKt (pid 4812) matches --uncaught.\n", result.stderr)
    }

    @Test
    fun `still follows until the timeout without the flags`() {
        writeLaunchedApp("ready\n")
        onPause = { count -> if (count == 1) appendToLog("Saved draft\n") }

        val result = run(listOf("logcat", "--follow", "--timeout", "1s"))

        assertEquals(ExitCode.DONE.value, result.statusCode, result.stderr)
        assertEquals("I ready\nI Saved draft\n", result.stdout)
        assertEquals(1_000L, nowMs)
    }

    private fun pause(millis: Long) {
        nowMs += millis
        pauseCount += 1
        onPause(pauseCount)
    }

    private fun appendToLog(text: String) {
        Files.writeString(defaultLogFile(home, LAUNCH_ID), text, StandardOpenOption.APPEND)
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
                clock = { nowMs },
                pause = ::pause,
                zone = ZoneId.of("UTC"),
                diagnoseNoApp = noDiagnosis,
            )
        val command = CdbCommand().subcommands(LogcatCommand(directory, setup))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
