package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class InspectableAppTest {
    @TempDir
    lateinit var home: Path

    private val notes = samplePortFile(pid = 101, name = "Notes")

    @Test
    fun `pins the app by the query given`() {
        writePortFile(home, notes)

        val inspectable = checkInspectable(runnerAnswering(home) { answered(inspectableInfo) }, "101")

        assertEquals(InspectableApp.Ready("101", notes), inspectable)
    }

    @Test
    fun `pins the only app by its name`() {
        writePortFile(home, notes)

        val inspectable = checkInspectable(runnerAnswering(home) { answered(inspectableInfo) }, null)

        assertEquals(InspectableApp.Ready("Notes", notes), inspectable)
    }

    @Test
    fun `refuses an agent without screenshot trees`() {
        writePortFile(home, notes)

        val inspectable = checkInspectable(runnerAnswering(home) { answered(oldInfo) }, null)

        val message =
            "The agent in Notes (pid 101) is older and doesn't support inspect; relaunch it with cdb launch"
        assertEquals(InspectableApp.Refused(CommandFailure(ExitCode.NO_APP, message)), inspectable)
    }

    @Test
    fun `refuses when no app is running`() {
        val inspectable = checkInspectable(runnerAnswering(home) { answered(inspectableInfo) }, null)

        assertEquals(
            InspectableApp.Refused(CommandFailure(ExitCode.NO_APP, DiscoveryText.noAppRunning(home))),
            inspectable,
        )
    }
}
