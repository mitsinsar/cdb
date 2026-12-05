package com.mitsinsar.cdb.cli.logcat

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.launch.defaultLogFile
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordText
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import com.mitsinsar.cdb.cli.selection.noAppContextIn
import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class LogSourceChoiceTest {
    private val home = Path.of("/home/me/.cdb")
    private val record = sampleRecord(launchId = "launch-1", name = "SampleAppKt", pid = 4812L)
    private val launched = samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = "launch-1")
    private val attached = samplePortFile(pid = 500L, name = "Notes").copy(isAttached = true)
    private val recordLog = Path.of("/home/me/.cdb/logs/launch-1.log")
    private val everyLogExists = SourceInputs(emptyList(), emptyList(), null, noAppContextIn(home)) { true }

    @Test
    fun `reads a launched app from its launch log`() {
        val choice = chooseLogSource(everyLogExists.copy(running = listOf(launched), records = listOf(record)))

        assertEquals(LogSourceChoice.LaunchLog(recordLog, "SampleAppKt", 4812L, true, "launch-1"), choice)
    }

    @Test
    fun `reads a launched app without a log file from its agent`() {
        val inputs = everyLogExists.copy(running = listOf(launched), records = listOf(record), logExists = { false })

        assertEquals(LogSourceChoice.Agent(launched), chooseLogSource(inputs))
    }

    @Test
    fun `reads an attached app from its agent`() {
        val choice = chooseLogSource(everyLogExists.copy(running = listOf(attached), records = listOf(record)))

        assertEquals(LogSourceChoice.Agent(attached), choice)
    }

    @Test
    fun `reads an app that has died from its last launch`() {
        val inputs = everyLogExists.copy(running = listOf(attached), records = listOf(record), query = "SampleAppKt")

        val choice = chooseLogSource(inputs)

        assertEquals(LogSourceChoice.LaunchLog(recordLog, "SampleAppKt", 4812L, false, "launch-1"), choice)
    }

    @Test
    fun `reads the newest launch when nothing runs and no app is named`() {
        val older = sampleRecord(launchId = "launch-0", name = "Older").copy(startedAt = "2026-11-30T10:00:00Z")

        val choice = chooseLogSource(everyLogExists.copy(records = listOf(older, record)))

        assertEquals(LogSourceChoice.LaunchLog(recordLog, "SampleAppKt", 4812L, false, "launch-1"), choice)
    }

    @Test
    fun `finds a launch by its id`() {
        val inputs = everyLogExists.copy(running = listOf(launched), records = listOf(record), query = "launch-1")

        val choice = chooseLogSource(inputs)

        assertEquals(LogSourceChoice.LaunchLog(recordLog, "SampleAppKt", 4812L, true, "launch-1"), choice)
    }

    @Test
    fun `reads a running launch named by its id from its agent when it has no log file`() {
        val inputs =
            everyLogExists.copy(
                running = listOf(launched),
                records = listOf(record),
                query = "launch-1",
                logExists = { false },
            )

        assertEquals(LogSourceChoice.Agent(launched), chooseLogSource(inputs))
    }

    @Test
    fun `uses the default log path when the record is missing`() {
        val choice = chooseLogSource(everyLogExists.copy(running = listOf(launched)))

        val expected =
            LogSourceChoice.LaunchLog(
                defaultLogFile(home, "launch-1"),
                "SampleAppKt",
                4812L,
                true,
                "launch-1",
            )
        assertEquals(expected, choice)
    }

    @Test
    fun `says there is no launch log when the app that has died was launched with attach`() {
        val attachedLaunch = record.copy(logFile = null)

        val choice = chooseLogSource(everyLogExists.copy(records = listOf(attachedLaunch))) as LogSourceChoice.Failed

        assertEquals(ExitCode.NO_APP, choice.failure.exitCode)
        assertEquals(LogcatText.noLaunchLog("SampleAppKt", "launch-1"), choice.failure.message)
    }

    @Test
    fun `reads a running app launched with attach from its agent`() {
        val attachedLaunch = record.copy(logFile = null)

        val choice = chooseLogSource(everyLogExists.copy(running = listOf(launched), records = listOf(attachedLaunch)))

        assertEquals(LogSourceChoice.Agent(launched), choice)
    }

    @Test
    fun `lists running apps and launches when nothing matches`() {
        val inputs = everyLogExists.copy(running = listOf(attached), records = listOf(record), query = "Foo")

        val choice = chooseLogSource(inputs) as LogSourceChoice.Failed

        val expected =
            LaunchRecordText.noAppOrLaunch(
                "Foo",
                listOf(CliText.appLabel("Notes", 500L)),
                listOf(LaunchRecordText.launchLabel("SampleAppKt", "launch-1")),
            )
        assertEquals(ExitCode.NO_APP, choice.failure.exitCode)
        assertEquals(expected, choice.failure.message)
    }

    @Test
    fun `fails as selection does when several apps run`() {
        val choice =
            chooseLogSource(
                everyLogExists.copy(running = listOf(attached, launched)),
            ) as LogSourceChoice.Failed

        assertEquals(ExitCode.NO_APP, choice.failure.exitCode)
        assertTrue(choice.failure.message.startsWith("Several apps are running"), choice.failure.message)
    }
}
