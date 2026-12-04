package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogFiles
import com.mitsinsar.cdb.agent.postToEventQueue
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.window.AwtWindowHandle
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.WindowSettle
import com.mitsinsar.cdb.agent.window.WindowWaitClock
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import javax.swing.JFrame
import javax.swing.JMenuItem
import javax.swing.KeyStroke

@Tag("real-awt")
class MenuBarReaderRealAwtTest {
    private val sample = SampleMenuBar()
    private val frame = JFrame("cdb sample").apply { jMenuBar = sample.menuBar }
    private val handle = AwtWindowHandle(frame, ::postToEventQueue, FileDialogFiles(instrumentation = null))
    private val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)
    private val immediateSettle =
        object : WindowSettle {
            override fun <T> awaitAfter(change: () -> T): T = change()
        }
    private val setup =
        WindowCommandSetup(
            edtRunner,
            immediateSettle,
            WindowWaitClock(System::nanoTime) {},
            ::postToEventQueue,
            FileDialogFiles(instrumentation = null),
        )

    @AfterEach
    fun disposeFrame() {
        frame.dispose()
    }

    @Test
    fun `lists menus, items, shortcuts and check states`() {
        val menus = readMenus()

        val expected =
            listOf(
                menu(
                    "View",
                    item("Work", MenuEntryKind.ITEM).copy(shortcut = "meta+3"),
                    item("Dark mode", MenuEntryKind.CHECK_ITEM).copy(isChecked = true),
                    item("Compact", MenuEntryKind.RADIO_ITEM).copy(isChecked = false),
                    item("Export…", MenuEntryKind.ITEM).copy(isEnabled = false),
                ),
                menu("Help"),
            )
        assertEquals(expected, menus)
    }

    @Test
    fun `skips separators`() {
        val names = readMenus().first().children.map { entry -> entry.name }

        assertEquals(listOf("Work", "Dark mode", "Compact", "Export…"), names)
    }

    @Test
    fun `gives no shortcut when the accelerator is a typed character`() {
        val typed = JMenuItem("Typed").apply { accelerator = KeyStroke.getKeyStroke('k') }
        sample.menuBar.getMenu(0).add(typed)

        val typedEntry = readMenus().first().children.last()

        assertEquals(null, typedEntry.shortcut)
    }

    @Test
    fun `invokes an item's action once`() {
        invoke("View", "Work")

        assertEquals(1, sample.workCount)
    }

    @Test
    fun `toggles a check item`() {
        invoke("View", "Dark mode")

        assertFalse(sample.darkMode.isSelected)
    }

    @Test
    fun `answers a check item's state after its click`() {
        val outcome = invoke("View", "Dark mode")

        val invoked = (outcome as Outcome.Success).result as CommandResult.MenuInvoked
        assertEquals(false, invoked.item.isChecked)
    }

    @Test
    fun `does not invoke a disabled item`() {
        val outcome = invoke("View", "Export…")

        assertTrue(outcome is Outcome.Failure)
        assertEquals(0, sample.exportCount)
    }

    private fun readMenus(): List<MenuEntry> {
        val read = edtRunner.run { readMenuBar(checkNotNull(handle.menuBar)).menus }
        return (read as EdtOutcome.Done).value
    }

    private fun invoke(vararg path: String): Outcome {
        val command = InvokeMenuCommand(setup) { listOf(handle) }
        val outcome = command.handle(Command.InvokeMenu(window = null, path.toList()), ClientLink { false })
        EventQueue.invokeAndWait {}
        return outcome
    }

    private fun item(
        name: String,
        kind: MenuEntryKind,
    ) = MenuEntry(name, kind, shortcut = null, isEnabled = true, isChecked = null, children = emptyList())

    private fun menu(
        name: String,
        vararg children: MenuEntry,
    ) = MenuEntry(name, MenuEntryKind.MENU, null, isEnabled = true, isChecked = null, children.toList())
}
