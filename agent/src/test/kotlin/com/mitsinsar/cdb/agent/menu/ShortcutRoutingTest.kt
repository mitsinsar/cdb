package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogFiles
import com.mitsinsar.cdb.agent.input.KeyRoute
import com.mitsinsar.cdb.agent.input.KeyRouting
import com.mitsinsar.cdb.agent.window.FakeWindowHandle
import com.mitsinsar.cdb.agent.window.FakeWindowState
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.WindowSettle
import com.mitsinsar.cdb.agent.window.WindowWaitClock
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.AWTEvent
import java.awt.event.InvocationEvent
import javax.swing.JMenuBar

private val workShortcut = KeyPress(KeyName.DIGIT_3, setOf(KeyModifier.META))
private val unboundShortcut = KeyPress(KeyName.DIGIT_4, setOf(KeyModifier.META))

class ShortcutRoutingTest {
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
    private val sample = SampleMenuBar()
    private val window = FakeWindowHandle(FakeWindowState(title = "cdb sample", menuBar = sample.menuBar))

    @Test
    fun `routes a key that matches an item's shortcut`() {
        val routes = routesWith(isScreenMenuBar = { true }, listOf(workShortcut))

        assertEquals(listOf(listOf("View", "Work")), routes.map { route -> (route as KeyRoute.ToMenuItem).path })
    }

    @Test
    fun `clicks the item when its routed key is pressed`() {
        val route = routesWith(isScreenMenuBar = { true }, listOf(workShortcut)).single() as KeyRoute.ToMenuItem

        route.click()
        postedEvents.forEach { event -> (event as InvocationEvent).dispatch() }

        assertEquals(1, sample.workCount)
    }

    @Test
    fun `reads the item as disabled once the app disables it after routing`() {
        val route = routesWith(isScreenMenuBar = { true }, listOf(workShortcut)).single() as KeyRoute.ToMenuItem
        val work = sample.menuBar.getMenu(0).getItem(0)

        work.isEnabled = false

        assertEquals(false, route.isEnabled())
        assertEquals(AgentError.BadRequest("\"Work\" is disabled"), route.disabledRefusal)
    }

    @Test
    fun `posts a key that matches no shortcut`() {
        val routes = routesWith(isScreenMenuBar = { true }, listOf(unboundShortcut))

        assertEquals(listOf(KeyRoute.ToFocusedElement(unboundShortcut)), routes)
    }

    @Test
    fun `does not route with an in-window menu bar`() {
        val routes = routesWith(isScreenMenuBar = { false }, listOf(workShortcut))

        assertEquals(listOf(KeyRoute.ToFocusedElement(workShortcut)), routes)
    }

    @Test
    fun `does not route when several windows have a screen menu bar`() {
        val otherWindow = FakeWindowHandle(FakeWindowState(title = "other", menuBar = SampleMenuBar().menuBar))
        val router = MenuShortcutRouter(setup, { listOf(window, otherWindow) }) { true }

        val routing = router.route(listOf(workShortcut), window = null)

        assertEquals(KeyRouting.Routed(listOf(KeyRoute.ToFocusedElement(workShortcut))), routing)
    }

    @Test
    fun `routes through the only frame when a dialog also has a screen menu bar`() {
        val dialogMenuBar = SampleMenuBar().menuBar
        val dialog =
            FakeWindowHandle(FakeWindowState(title = "dialog", kind = WindowKind.DIALOG, menuBar = dialogMenuBar))
        val router = MenuShortcutRouter(setup, { listOf(window, dialog) }) { true }

        val routing = router.route(listOf(workShortcut), window = null)

        val routes = (routing as KeyRouting.Routed).routes
        assertEquals(listOf(listOf("View", "Work")), routes.map { route -> (route as KeyRoute.ToMenuItem).path })
    }

    private fun routesWith(
        isScreenMenuBar: (JMenuBar) -> Boolean,
        keys: List<KeyPress>,
    ): List<KeyRoute> {
        val router = MenuShortcutRouter(setup, { listOf(window) }, isScreenMenuBar)
        return (router.route(keys, window = null) as KeyRouting.Routed).routes
    }
}
