@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.NodeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val MENU_BAR_PROPERTY = "cdb.sample.menuBar"
private const val SCREEN_MENU_BAR_ARGUMENT = "-Dapple.laf.useScreenMenuBar=true"
private const val VIEW_MENU = "View"
private const val WORK_ITEM = "Work"
private const val DARK_MODE_ITEM = "Dark mode"
private const val EXPORT_ITEM = "Export…"
private const val HELP_MENU = "Help"
private const val ABOUT_ITEM = "About sample"
private const val ABOUT_LINE = "cdb-sample: menu about"
private const val WORK_LINE = "cdb-sample: menu work"
private const val DARK_MODE_TRUE_LINE = "cdb-sample: dark mode true"
private const val DARK_MODE_FALSE_LINE = "cdb-sample: dark mode false"
private const val MENU_READY_TIMEOUT_MS = 10_000L
private const val SECOND_LINE_CHECK_MS = 1_000L

class MenuBarTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `lists the sample's menu bar`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val menus = withMenuBar(sample, cdbHome) { app -> awaitMenus(app) }

        assertEquals(listOf(VIEW_MENU, HELP_MENU), menus.map { menu -> menu.name })
        val viewItems = menus.first().children
        assertEquals(listOf(WORK_ITEM, DARK_MODE_ITEM, EXPORT_ITEM), viewItems.map { item -> item.name })
        assertFalse(viewItems.last().isEnabled, "The export item is enabled")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `chooses an item from the menu bar`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withMenuBar(sample, cdbHome) { app ->
            awaitMenus(app)

            val result = app.client.send(Command.InvokeMenu(window = null, path = listOf(HELP_MENU, ABOUT_ITEM)))

            assertTrue(successOf(result) is CommandResult.MenuInvoked, "Menu answered $result")
            assertEquals(ABOUT_LINE, app.awaitOutputLine(ABOUT_LINE))
            assertFalse(hasSecondLine(app, ABOUT_LINE), "The item was chosen more than once")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `toggles a check item twice`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val states =
            withMenuBar(sample, cdbHome) { app ->
                awaitMenus(app)
                val path = listOf(VIEW_MENU, DARK_MODE_ITEM)
                val first = invokedItemOf(app.client.send(Command.InvokeMenu(window = null, path = path)))
                val second = invokedItemOf(app.client.send(Command.InvokeMenu(window = null, path = path)))
                assertEquals(DARK_MODE_TRUE_LINE, app.awaitOutputLine(DARK_MODE_TRUE_LINE))
                assertEquals(DARK_MODE_FALSE_LINE, app.awaitOutputLine(DARK_MODE_FALSE_LINE))
                listOf(first?.isChecked, second?.isChecked)
            }

        assertEquals(listOf(true, false), states)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `refuses a disabled item`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withMenuBar(sample, cdbHome) { app ->
                awaitMenus(app)
                app.client.send(Command.InvokeMenu(window = null, path = listOf(VIEW_MENU, EXPORT_ITEM)))
            }

        assertEquals(AgentError.BadRequest("\"$EXPORT_ITEM\" is disabled"), errorOf(result))
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `routes a shortcut to its item with the screen menu bar`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val options = menuBarOptions(jvmArguments = listOf(SCREEN_MENU_BAR_ARGUMENT))
        SampleAppProcess.start(sample, cdbHome, options).use { app ->
            app.awaitReady()
            awaitMenus(app)
            val shortcut = Command.Key(listOf(KeyPress(KeyName.DIGIT_3, setOf(KeyModifier.META))), null, window = null)

            val result = app.client.send(shortcut)

            val pressed = successOf(result) as? CommandResult.Pressed
            assertEquals(listOf(listOf(VIEW_MENU, WORK_ITEM)), pressed?.menuItems, "Key answered $result")
            assertEquals(WORK_LINE, app.awaitOutputLine(WORK_LINE))
            assertFalse(hasSecondLine(app, WORK_LINE), "The shortcut was routed more than once")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `marks menu bar nodes in a dump`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val nodes =
            withMenuBar(sample, cdbHome) { app ->
                awaitMenus(app)
                dumpNodes(app)
            }

        val menuBarNodes = nodes.filter { node -> NodeState.IN_MENU_BAR in node.states }
        val menuBarNames = menuBarNodes.mapNotNull { node -> node.name }
        assertTrue(menuBarNames.containsAll(listOf(VIEW_MENU, HELP_MENU)), "Menu bar nodes: $menuBarNames")
    }

    private fun invokedItemOf(result: ClientResult): MenuEntry? =
        (successOf(result) as? CommandResult.MenuInvoked)?.item

    private fun menuBarOptions(jvmArguments: List<String> = emptyList()): SampleAppOptions =
        SampleAppOptions(systemProperties = mapOf(MENU_BAR_PROPERTY to "true"), jvmArguments = jvmArguments)

    private fun awaitMenus(app: SampleAppProcess): List<MenuEntry> {
        val menus =
            awaitValue(MENU_READY_TIMEOUT_MS) {
                (successOf(app.client.send(Command.ListMenu(window = null))) as? CommandResult.MenuList)?.menus
            }
        return checkNotNull(menus) { "The sample showed no menu bar within $MENU_READY_TIMEOUT_MS ms" }
    }

    private fun hasSecondLine(
        app: SampleAppProcess,
        line: String,
    ): Boolean = awaitCondition(SECOND_LINE_CHECK_MS) { lineCount(app, line) > 1 }

    private fun lineCount(
        app: SampleAppProcess,
        line: String,
    ): Int = Files.readAllLines(app.stdoutFile).count { output -> output == line }

    private fun <T> withMenuBar(
        sample: SampleAppBuild,
        cdbHome: Path,
        action: (SampleAppProcess) -> T,
    ): T =
        SampleAppProcess.start(sample, cdbHome, menuBarOptions()).use { app ->
            app.awaitReady()
            action(app)
        }
}
