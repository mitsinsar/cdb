package com.mitsinsar.cdb.cli.shell

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.selection.PendingDiagnosis
import com.mitsinsar.cdb.cli.selection.START_AN_APP
import com.mitsinsar.cdb.cli.selection.noAppContextIn
import com.mitsinsar.cdb.client.discovery.DiscoveryText
import com.mitsinsar.cdb.client.discovery.RunningApps
import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class ShellAppChoiceTest {
    private val home = Path.of("/home/ada/.cdb")
    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")

    @Test
    fun `uses the only running app's name`() {
        val choice =
            chooseShellApp(RunningApps.Listed(listOf(notes), removedCount = 0), query = null) { noAppContextIn(home) }

        assertEquals(ShellAppChoice.Chosen("Notes", isRunning = true), choice)
    }

    @Test
    fun `uses the given app even when it is not running`() {
        val choices =
            listOf(
                chooseShellApp(
                    RunningApps.Listed(listOf(notes), removedCount = 0),
                    query = "Demo",
                ) { noAppContextIn(home) },
                chooseShellApp(
                    RunningApps.Listed(listOf(notes), removedCount = 0),
                    query = "101",
                ) { noAppContextIn(home) },
            )

        assertEquals(listOf(ShellAppChoice.Chosen("Demo", false), ShellAppChoice.Chosen("101", true)), choices)
    }

    @Test
    fun `fails with the existing text when no app runs`() {
        val choice =
            chooseShellApp(RunningApps.Listed(emptyList(), removedCount = 0), query = null) { noAppContextIn(home) }

        assertEquals(ShellAppChoice.Failed(CommandFailure(ExitCode.NO_APP, DiscoveryText.noAppRunning(home))), choice)
    }

    @Test
    fun `adds the diagnosis when no app runs`() {
        val noApps = RunningApps.Listed(emptyList(), removedCount = 0)

        val choice = chooseShellApp(noApps, query = null) { noAppContextIn(home, listOf(START_AN_APP)) }

        val failure =
            CommandFailure(ExitCode.NO_APP, DiscoveryText.noAppRunning(home), PendingDiagnosis { listOf(START_AN_APP) })
        assertEquals(ShellAppChoice.Failed(failure), choice)
    }

    @Test
    fun `fails with the existing text when several run`() {
        val choice =
            chooseShellApp(
                RunningApps.Listed(listOf(notes, mail), removedCount = 0),
                query = null,
            ) { noAppContextIn(home) }

        val message = "Several apps are running: Notes (pid 101), Mail (pid 202). Pick one with -a <name or pid>."
        assertEquals(ShellAppChoice.Failed(CommandFailure(ExitCode.NO_APP, message)), choice)
    }
}
