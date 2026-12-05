package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordText
import com.mitsinsar.cdb.cli.launchrecord.LaunchSearch
import com.mitsinsar.cdb.cli.launchrecord.launchRecordPath
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import com.mitsinsar.cdb.cli.selection.START_AN_APP
import com.mitsinsar.cdb.cli.selection.noAppContextIn
import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class RestartTargetTest {
    private val home = Path.of("/home/me/.cdb")
    private val record = sampleRecord(launchId = "launch-1", name = "SampleAppKt", pid = 4812L)
    private val launched = samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = "launch-1")

    @Test
    fun `restarts a launched app from its record`() {
        val target = chooseRestartTarget(LaunchSearch(listOf(launched), listOf(record), null), noAppContextIn(home))

        assertEquals(RestartTarget.Running(launched, record, listOf(launched)), target)
    }

    @Test
    fun `includes the other apps of the same launch`() {
        val child = samplePortFile(pid = 4813L, name = "Helper").copy(launchId = "launch-1")
        val other = samplePortFile(pid = 600L, name = "Other").copy(launchId = "launch-2")

        val target =
            chooseRestartTarget(
                LaunchSearch(listOf(launched, child, other), listOf(record), "SampleAppKt"),
                noAppContextIn(home),
            )

        assertEquals(RestartTarget.Running(launched, record, listOf(launched, child)), target)
    }

    @Test
    fun `starts a stopped app from its record`() {
        val target = chooseRestartTarget(LaunchSearch(emptyList(), listOf(record), "SampleAppKt"), noAppContextIn(home))

        assertEquals(RestartTarget.Stopped(record), target)
    }

    @Test
    fun `finds a running app by its launch id`() {
        val target =
            chooseRestartTarget(LaunchSearch(listOf(launched), listOf(record), "launch-1"), noAppContextIn(home))

        assertEquals(RestartTarget.Running(launched, record, listOf(launched)), target)
    }

    @Test
    fun `restarts an app that cdb launched and loaded its agent into`() {
        val loaded = launched.copy(isAttached = true)

        val target = chooseRestartTarget(LaunchSearch(listOf(loaded), listOf(record), null), noAppContextIn(home))

        assertEquals(RestartTarget.Running(loaded, record, listOf(loaded)), target)
    }

    @Test
    fun `refuses an attached app`() {
        val attached = launched.copy(launchId = null, isAttached = true)

        val target = chooseRestartTarget(LaunchSearch(listOf(attached), listOf(record), null), noAppContextIn(home))

        assertEquals(refusal(RestartRefusalText.attached("SampleAppKt (pid 4812)")), target)
    }

    @Test
    fun `refuses an app started without cdb launch`() {
        val target =
            chooseRestartTarget(
                LaunchSearch(listOf(launched.copy(launchId = null)), listOf(record), null),
                noAppContextIn(home),
            )

        assertEquals(refusal(RestartRefusalText.notLaunched("SampleAppKt (pid 4812)")), target)
    }

    @Test
    fun `refuses a launched app whose record is missing`() {
        val target = chooseRestartTarget(LaunchSearch(listOf(launched), emptyList(), null), noAppContextIn(home))

        val recordFile = launchRecordPath(home, "launch-1")
        assertEquals(refusal(RestartRefusalText.recordMissing("SampleAppKt (pid 4812)", 4812L, recordFile)), target)
    }

    @Test
    fun `adds the diagnosis when no app runs and no launch is recorded`() {
        val search = LaunchSearch(emptyList(), emptyList(), null)

        val target = chooseRestartTarget(search, noAppContextIn(home, listOf(START_AN_APP))) as RestartTarget.NotFound

        assertEquals(listOf(START_AN_APP), target.failure.diagnosis.lines)
    }

    @Test
    fun `finds nothing for an unknown name`() {
        val target =
            chooseRestartTarget(
                LaunchSearch(listOf(launched), listOf(record), "Foo"),
                noAppContextIn(home),
            ) as RestartTarget.NotFound

        val expected =
            LaunchRecordText.noAppOrLaunch(
                "Foo",
                listOf("SampleAppKt (pid 4812)"),
                listOf(LaunchRecordText.launchLabel("SampleAppKt", "launch-1")),
            )
        assertEquals(ExitCode.NO_APP, target.failure.exitCode)
        assertEquals(expected, target.failure.message)
    }

    private fun refusal(message: String): RestartTarget =
        RestartTarget.Refused(CommandFailure(ExitCode.BAD_USAGE, message))
}
