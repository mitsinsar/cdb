package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.input.KeyRoute
import com.mitsinsar.cdb.agent.input.KeyRouting
import com.mitsinsar.cdb.agent.input.ShortcutRouter
import com.mitsinsar.cdb.agent.window.DescribedWindow
import com.mitsinsar.cdb.agent.window.WindowChoice
import com.mitsinsar.cdb.agent.window.WindowCommandSetup
import com.mitsinsar.cdb.agent.window.WindowHandle
import com.mitsinsar.cdb.agent.window.chooseWindow
import com.mitsinsar.cdb.agent.window.describeWindows
import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.window.WindowKind
import java.awt.AWTEvent
import javax.swing.JMenuBar
import javax.swing.JMenuItem

internal class MenuShortcutRouter(
    private val setup: WindowCommandSetup,
    private val showing: () -> List<WindowHandle>,
    private val isScreenMenuBar: (JMenuBar) -> Boolean,
) : ShortcutRouter {
    override fun route(
        keys: List<KeyPress>,
        window: WindowSelector?,
    ): KeyRouting =
        when (val outcome = setup.edtRunner.run { routesOn(keys, window) }) {
            is EdtOutcome.Done -> KeyRouting.Routed(outcome.value)
            EdtOutcome.TimedOut -> KeyRouting.Refused(AgentError.Timeout(setup.edtRunner.timeoutMessage))
            is EdtOutcome.Failed -> KeyRouting.Refused(agentErrorOf(outcome.error))
        }

    private fun routesOn(
        keys: List<KeyPress>,
        window: WindowSelector?,
    ): List<KeyRoute> {
        val menuBar = routingMenuBar(describeWindows(showing()), window)
        val itemsByShortcut = menuBar?.let(::enabledItemsByShortcut).orEmpty()
        return keys.map { keyPress -> routeFor(keyPress, itemsByShortcut) }
    }

    private fun routeFor(
        keyPress: KeyPress,
        itemsByShortcut: Map<KeyPress, ShortcutItem>,
    ): KeyRoute {
        val shortcutItem = itemsByShortcut[keyPress] ?: return KeyRoute.ToFocusedElement(keyPress)
        return ShortcutItemRoute(shortcutItem, setup.post)
    }

    private fun routingMenuBar(
        described: List<DescribedWindow>,
        selector: WindowSelector?,
    ): JMenuBar? {
        if (selector == null) return described.filter(::isFrame).mapNotNull(::screenMenuBarOf).singleOrNull()
        val choice = chooseWindow(described, selector) as? WindowChoice.Chosen ?: return null
        return screenMenuBarOf(choice.window)
    }

    private fun isFrame(window: DescribedWindow): Boolean = window.info.kind == WindowKind.FRAME

    private fun screenMenuBarOf(window: DescribedWindow): JMenuBar? = window.handle.menuBar?.takeIf(isScreenMenuBar)
}

private class ShortcutItem(
    val path: List<String>,
    val item: JMenuItem,
)

private class ShortcutItemRoute(
    private val shortcutItem: ShortcutItem,
    private val post: (AWTEvent) -> Unit,
) : KeyRoute.ToMenuItem {
    override val path: List<String> = shortcutItem.path
    override val disabledRefusal: AgentError = AgentError.BadRequest(disabledItemText(path.last()))

    override fun isEnabled(): Boolean = shortcutItem.item.isEnabled

    override fun click() = postMenuClick(post, shortcutItem.item)
}

private fun enabledItemsByShortcut(menuBar: JMenuBar): Map<KeyPress, ShortcutItem> {
    val contents = readMenuBar(menuBar)
    return enabledItemPaths(contents.menus, parentPath = emptyList())
        .mapNotNull { path -> shortcutEntryOf(ShortcutItem(path, contents.itemAt(path))) }
        .distinctBy { (keyPress, _) -> keyPress }
        .toMap()
}

private fun shortcutEntryOf(shortcutItem: ShortcutItem): Pair<KeyPress, ShortcutItem>? {
    val accelerator = shortcutItem.item.accelerator ?: return null
    val keyPress = shortcutKeyPress(accelerator.keyCode, accelerator.modifiers) ?: return null
    return keyPress to shortcutItem
}

private fun enabledItemPaths(
    level: List<MenuEntry>,
    parentPath: List<String>,
): List<List<String>> = level.flatMap { entry -> enabledItemPathsAt(entry, parentPath + entry.name) }

private fun enabledItemPathsAt(
    entry: MenuEntry,
    path: List<String>,
): List<List<String>> =
    when {
        entry.kind == MenuEntryKind.MENU -> enabledItemPaths(entry.children, path)
        entry.isEnabled -> listOf(path)
        else -> emptyList()
    }
