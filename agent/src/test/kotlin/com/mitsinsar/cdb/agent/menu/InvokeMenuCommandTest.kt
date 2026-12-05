package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogFiles
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.WindowSettle
import com.mitsinsar.cdb.agent.window.WindowWaitClock
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.AWTEvent
import java.awt.EventQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val SHORT_EDT_TIMEOUT_MS = 200L
private const val STEP_START_WAIT_MS = 5_000L

class InvokeMenuCommandTest {
    private val postedEvents = mutableListOf<AWTEvent>()
    private val immediateSettle =
        object : WindowSettle {
            override fun <T> awaitAfter(change: () -> T): T = change()
        }
    private val setup =
        WindowCommandSetup(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            immediateSettle,
            WindowWaitClock(System::nanoTime) {},
            post = { event -> postedEvents += event },
            FileDialogFiles(instrumentation = null),
        )
    private val window = FakeWindowHandle(FakeWindowState(title = "cdb sample", menuBar = SampleMenuBar().menuBar))
    private val command = InvokeMenuCommand(setup) { listOf(window) }

    @Test
    fun `answers the menu path that was invoked`() {
        val outcome = command.handle(Command.InvokeMenu(window = null, listOf("view", "work")), ClientLink { false })

        val invoked = (outcome as Outcome.Success).result as CommandResult.MenuInvoked
        assertEquals(listOf("View", "Work"), invoked.path)
        assertEquals("Work", invoked.item.name)
        assertEquals(1, postedEvents.size)
    }

    @Test
    fun `answers the closest names for a missing item`() {
        val outcome = command.handle(Command.InvokeMenu(window = null, listOf("View", "Wrk")), ClientLink { false })

        val notFound = (outcome as Outcome.Failure).error as AgentError.NotFound
        assertEquals(MissingSubject.MENU, notFound.subject)
        assertEquals("Work", notFound.closest.first())
        assertEquals(emptyList<AWTEvent>(), postedEvents)
    }

    @Test
    fun `refuses a path that ends on a menu with its items`() {
        val outcome = command.handle(Command.InvokeMenu(window = null, listOf("View")), ClientLink { false })

        val message = "\"View\" is a menu; name one of its items: \"Work\", \"Dark mode\", \"Compact\", \"Export…\""
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `says a menu has no readable items when the path ends on an empty menu`() {
        val outcome = command.handle(Command.InvokeMenu(window = null, listOf("Help")), ClientLink { false })

        val message = "\"Help\" has no items cdb can read; menus the app fills only when opened can't be read"
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `says a menu has no readable items when a name follows an empty menu`() {
        val outcome = command.handle(Command.InvokeMenu(window = null, listOf("Help", "About")), ClientLink { false })

        val message = "\"Help\" has no items cdb can read; menus the app fills only when opened can't be read"
        assertEquals(Outcome.Failure(AgentError.BadRequest(message)), outcome)
    }

    @Test
    fun `refuses a path that goes on past an item`() {
        val path = listOf("View", "Work", "Now")

        val outcome = command.handle(Command.InvokeMenu(window = null, path), ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.BadRequest("\"Work\" is an item, not a menu")), outcome)
        assertEquals(emptyList<AWTEvent>(), postedEvents)
    }

    @Test
    fun `refuses a disabled item`() {
        val outcome = command.handle(Command.InvokeMenu(window = null, listOf("View", "Export")), ClientLink { false })

        assertEquals(Outcome.Failure(AgentError.BadRequest("\"Export…\" is disabled")), outcome)
        assertEquals(emptyList<AWTEvent>(), postedEvents)
    }

    @Test
    fun `posts no click when the step outlives its timeout`() {
        val stepStarted = CountDownLatch(1)
        val stepRelease = CountDownLatch(1)
        val slowShowing = {
            stepStarted.countDown()
            stepRelease.await()
            listOf(window)
        }
        val shortSetup = setup.copy(edtRunner = EdtRunner(SHORT_EDT_TIMEOUT_MS, System::nanoTime))

        val outcome =
            InvokeMenuCommand(shortSetup, slowShowing)
                .handle(Command.InvokeMenu(window = null, listOf("View", "Work")), ClientLink { false })
        stepRelease.countDown()
        val hasStepStarted = stepStarted.await(STEP_START_WAIT_MS, TimeUnit.MILLISECONDS)
        EventQueue.invokeAndWait {}

        assertTrue(hasStepStarted)
        assertTrue((outcome as Outcome.Failure).error is AgentError.Timeout)
        assertEquals(emptyList<AWTEvent>(), postedEvents)
    }

    @Test
    fun `answers the item read before the click when the app rebuilt its menu`() {
        val sample = SampleMenuBar()
        val rebuilding = setup.copy(post = { sample.menuBar.getMenu(0).removeAll() })
        val rebuiltWindow = FakeWindowHandle(FakeWindowState(menuBar = sample.menuBar))

        val outcome =
            InvokeMenuCommand(rebuilding) { listOf(rebuiltWindow) }
                .handle(Command.InvokeMenu(window = null, listOf("View", "Dark mode")), ClientLink { false })

        val invoked = (outcome as Outcome.Success).result as CommandResult.MenuInvoked
        assertEquals(true, invoked.item.isChecked)
    }
}
