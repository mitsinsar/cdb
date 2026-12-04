package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogFiles
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import com.mitsinsar.cdb.protocol.window.WindowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Frame

private const val CLOSE_TIMEOUT_MS = 500L
private val minimise = Command.ChangeWindow(null, WindowChange.Minimise)

class ChangeWindowCommandTest {
    private val connectedClient = ClientLink { false }
    private val clock = FakeWindowClock()
    private val settleSteps = mutableListOf<String>()
    private val settle =
        object : WindowSettle {
            override fun <T> awaitAfter(change: () -> T): T {
                settleSteps += "before change"
                return change().also { settleSteps += "after change" }
            }
        }
    private val setup =
        WindowCommandSetup(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            settle,
            clock.windowWaitClock,
            post = {},
            FileDialogFiles(instrumentation = null),
        )

    @Test
    fun `moves the chosen window and describes it after settling`() {
        val main = FakeWindowHandle(FakeWindowState(title = "cdb sample"))
        val dialog = FakeWindowHandle(FakeWindowState(title = "Dialog"))

        val move = WindowChange.Move(-19_000, -19_500)

        val outcome = changeWindow(listOf(main, dialog), move, WindowSelector.ByTitle("Dialog"))

        val window = changedWindow(outcome)
        assertEquals(1, window.index)
        assertEquals(Bounds(x = -19_000.0, y = -19_500.0, width = 900.0, height = 400.0), window.bounds)
        assertEquals(listOf("moveTo"), dialog.calls)
        assertEquals(emptyList<String>(), main.calls)
        assertEquals(listOf("before change", "after change"), settleSteps)
    }

    @Test
    fun `resizes the chosen window`() {
        val main = FakeWindowHandle()

        val outcome = changeWindow(listOf(main), WindowChange.Resize(400, 250))

        assertEquals(Bounds(x = -20_000.0, y = -20_000.0, width = 400.0, height = 250.0), changedWindow(outcome).bounds)
    }

    @Test
    fun `minimises a frame`() {
        val main = FakeWindowHandle()

        val outcome = changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(listOf(WindowState.MINIMISED), changedWindow(outcome).states)
    }

    @Test
    fun `keeps a maximised frame maximised when minimising it`() {
        val main = FakeWindowHandle(FakeWindowState(extendedState = Frame.MAXIMIZED_BOTH))

        val outcome = changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(listOf(WindowState.MINIMISED, WindowState.MAXIMISED), changedWindow(outcome).states)
    }

    @Test
    fun `restores a frame`() {
        val main = FakeWindowHandle(FakeWindowState(extendedState = Frame.ICONIFIED))

        val outcome = changeWindow(listOf(main), WindowChange.Restore)

        assertEquals(emptyList<WindowState>(), changedWindow(outcome).states)
    }

    @Test
    fun `waits until the system reports a frame minimised`() {
        val main = FakeWindowHandle(FakeWindowState(checksBeforeMinimisedReport = 2))

        changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(listOf(WINDOW_POLL_MS, WINDOW_POLL_MS), clock.pauses)
    }

    @Test
    fun `waits until the system reports a frame restored`() {
        val main = FakeWindowHandle(FakeWindowState(extendedState = Frame.ICONIFIED, checksBeforeMinimisedReport = 1))

        changeWindow(listOf(main), WindowChange.Restore)

        assertEquals(listOf(WINDOW_POLL_MS), clock.pauses)
    }

    @Test
    fun `stops waiting for the system report after the state wait`() {
        val main = FakeWindowHandle(FakeWindowState(reportsMinimisedChange = false))

        changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(WINDOW_STATE_WAIT_MS, clock.pauses.sum())
    }

    @Test
    fun `stops watching the frame once it is minimised`() {
        val main = FakeWindowHandle()

        changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(listOf(true), main.minimisedWatches.map { watch -> watch.isStopped })
    }

    @Test
    fun `stops watching the frame when the system does not report in time`() {
        val main = FakeWindowHandle(FakeWindowState(reportsMinimisedChange = false))

        changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(listOf(true), main.minimisedWatches.map { watch -> watch.isStopped })
    }

    @Test
    fun `stops watching the frame when minimising it fails`() {
        val main = FakeWindowHandle(FakeWindowState(failsToMinimise = true))

        changeWindow(listOf(main), WindowChange.Minimise)

        assertEquals(listOf(true), main.minimisedWatches.map { watch -> watch.isStopped })
    }

    @Test
    fun `stops watching the frame when settling after the change fails`() {
        val main = FakeWindowHandle()
        val failingSettle =
            object : WindowSettle {
                override fun <T> awaitAfter(change: () -> T): T {
                    change()
                    error("The fake settle failed.")
                }
            }
        val command = ChangeWindowCommand(setup.copy(settle = failingSettle)) { listOf(main) }

        runCatching { command.handle(minimise, connectedClient) }

        assertEquals(listOf(true), main.minimisedWatches.map { watch -> watch.isStopped })
    }

    @Test
    fun `answers a refusal without changing the window`() {
        val dialog = FakeWindowHandle(FakeWindowState(kind = WindowKind.DIALOG))

        val outcome = changeWindow(listOf(dialog), WindowChange.Minimise)

        val before = describeWindows(listOf(dialog)).single().info
        assertEquals(Outcome.Success(CommandResult.WindowRefused(before, WindowRefusal.NOT_A_FRAME)), outcome)
        assertEquals(emptyList<String>(), dialog.calls)
    }

    @Test
    fun `focuses a window and waits until it is focused`() {
        val main = FakeWindowHandle(FakeWindowState(extendedState = Frame.ICONIFIED))

        val outcome = changeWindow(listOf(main), WindowChange.Focus)

        assertEquals(listOf(WindowState.FOCUSED), changedWindow(outcome).states)
        assertEquals(emptyList<Long>(), clock.pauses)
        assertEquals(emptyList<String>(), settleSteps)
    }

    @Test
    fun `keeps a minimised maximised frame maximised when focusing it`() {
        val main = FakeWindowHandle(FakeWindowState(extendedState = Frame.MAXIMIZED_BOTH or Frame.ICONIFIED))

        val outcome = changeWindow(listOf(main), WindowChange.Focus)

        assertEquals(listOf(WindowState.MAXIMISED, WindowState.FOCUSED), changedWindow(outcome).states)
    }

    @Test
    fun `answers the window unfocused when focus does not arrive in time`() {
        val main = FakeWindowHandle(FakeWindowState(takesFocusWhenAsked = false))

        val outcome = changeWindow(listOf(main), WindowChange.Focus)

        assertEquals(emptyList<WindowState>(), changedWindow(outcome).states)
        assertEquals(WINDOW_FOCUS_WAIT_MS, clock.pauses.sum())
    }

    @Test
    fun `brings a window to the front only for focus`() {
        val changes =
            listOf(
                WindowChange.Move(0, 0),
                WindowChange.Resize(1, 1),
                WindowChange.Minimise,
                WindowChange.Restore,
                WindowChange.Focus,
            )

        val callsPerChange =
            changes.map { change ->
                val window = FakeWindowHandle()
                changeWindow(listOf(window), change)
                window.calls.contains("bringToFrontAndFocus")
            }

        assertEquals(listOf(false, false, false, false, true), callsPerChange)
    }

    @Test
    fun `answers a window miss with the showing titles`() {
        val main = FakeWindowHandle(FakeWindowState(title = "cdb sample"))

        val outcome = changeWindow(listOf(main), WindowChange.Move(0, 0), WindowSelector.ByTitle("Settings"))

        assertEquals(Outcome.Failure(AgentError.NotFound(listOf("cdb sample"), MissingSubject.WINDOW)), outcome)
        assertEquals(emptyList<String>(), main.calls)
    }

    @Test
    fun `answers several windows when none is named`() {
        val showing = listOf(FakeWindowHandle(), FakeWindowHandle(FakeWindowState(title = "Dialog")))

        val outcome = changeWindow(showing, WindowChange.Move(0, 0))

        val windows = describeWindows(showing).map { window -> window.info }
        assertEquals(Outcome.Failure(AgentError.Ambiguous(matches = emptyList(), windows = windows)), outcome)
    }

    @Test
    fun `closes a window and answers once it is gone`() {
        val main = FakeWindowHandle()

        val outcome = changeWindow(listOf(main), WindowChange.Close(CLOSE_TIMEOUT_MS))

        assertEquals(true, closedWindow(outcome).isClosed)
        assertEquals(emptyList<Long>(), clock.pauses)
    }

    @Test
    fun `answers still open when the window outlives the timeout`() {
        val main = FakeWindowHandle(FakeWindowState(closesWhenAsked = false))

        val outcome = changeWindow(listOf(main), WindowChange.Close(CLOSE_TIMEOUT_MS))

        assertEquals(false, closedWindow(outcome).isClosed)
        assertEquals(CLOSE_TIMEOUT_MS, clock.pauses.sum())
    }

    @Test
    fun `describes the window as it was before closing`() {
        val main = FakeWindowHandle(FakeWindowState(isFocused = true))
        val dialog = FakeWindowHandle(FakeWindowState(title = "Dialog"), owner = main)
        val showing = listOf(main, dialog)
        val before = describeWindows(showing)[1].info

        val outcome = changeWindow(showing, WindowChange.Close(CLOSE_TIMEOUT_MS), WindowSelector.ByIndex(1))

        assertEquals(before, closedWindow(outcome).window)
    }

    @Test
    fun `asks a window to close by posting and never disposes it`() {
        val main = FakeWindowHandle()

        changeWindow(listOf(main), WindowChange.Close(CLOSE_TIMEOUT_MS))

        assertEquals(listOf("askToClose"), main.calls)
        assertEquals(emptyList<String>(), settleSteps)
    }

    @Test
    fun `refuses to close a file dialog at once`() {
        val info = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = false)
        val dialog = FakeWindowHandle(FakeWindowState(kind = WindowKind.DIALOG, fileDialog = info))

        val outcome = changeWindow(listOf(dialog), WindowChange.Close(CLOSE_TIMEOUT_MS))

        val refused = (outcome as Outcome.Success).result as CommandResult.WindowRefused
        assertEquals(WindowRefusal.FILE_DIALOG, refused.reason)
        assertEquals(emptyList<String>(), dialog.calls)
        assertEquals(emptyList<Long>(), clock.pauses)
    }

    private fun changeWindow(
        showing: List<WindowHandle>,
        change: WindowChange,
        selector: WindowSelector? = null,
    ): Outcome = ChangeWindowCommand(setup) { showing }.handle(Command.ChangeWindow(selector, change), connectedClient)

    private fun changedWindow(outcome: Outcome): WindowInfo =
        ((outcome as Outcome.Success).result as CommandResult.WindowChanged).window

    private fun closedWindow(outcome: Outcome): CommandResult.WindowClosed =
        (outcome as Outcome.Success).result as CommandResult.WindowClosed
}
