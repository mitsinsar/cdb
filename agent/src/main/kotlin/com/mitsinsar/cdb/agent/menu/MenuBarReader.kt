package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.menu.MenuEntry
import com.mitsinsar.cdb.protocol.menu.MenuEntryKind
import java.awt.event.KeyEvent
import javax.swing.JCheckBoxMenuItem
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.JRadioButtonMenuItem

private class MenuNode(
    val item: JMenuItem,
    val children: List<MenuNode>,
) {
    val name: String get() = item.text.orEmpty()
}

internal fun readMenuBar(menuBar: JMenuBar): MenuBarContents {
    val nodes = menuBar.components.filterIsInstance<JMenuItem>().map(::readNode)
    val itemsByPath = itemPaths(nodes, parentPath = emptyList()).distinctBy { (path, _) -> path }.toMap()
    return MenuBarContents(nodes.map(::entryOf), itemsByPath)
}

private fun readNode(item: JMenuItem): MenuNode = MenuNode(item, childItemsOf(item).map(::readNode))

// getMenuComponents reads the popup's children without creating the popup or firing the app's MenuListeners,
// unlike getItem and getItemCount.
private fun childItemsOf(item: JMenuItem): List<JMenuItem> {
    val menu = item as? JMenu ?: return emptyList()
    return menu.menuComponents.filterIsInstance<JMenuItem>()
}

private fun entryOf(node: MenuNode): MenuEntry =
    MenuEntry(
        name = node.name,
        kind = kindOf(node.item),
        shortcut = shortcutOf(node.item),
        isEnabled = node.item.isEnabled,
        isChecked = checkedOf(node.item),
        children = node.children.map(::entryOf),
    )

private fun kindOf(item: JMenuItem): MenuEntryKind =
    when (item) {
        is JMenu -> MenuEntryKind.MENU
        is JCheckBoxMenuItem -> MenuEntryKind.CHECK_ITEM
        is JRadioButtonMenuItem -> MenuEntryKind.RADIO_ITEM
        else -> MenuEntryKind.ITEM
    }

private fun shortcutOf(item: JMenuItem): String? {
    val accelerator = item.accelerator ?: return null
    if (accelerator.keyCode == KeyEvent.VK_UNDEFINED) return null
    return shortcutText(accelerator.keyCode, accelerator.modifiers)
}

private fun checkedOf(item: JMenuItem): Boolean? =
    when (item) {
        is JCheckBoxMenuItem, is JRadioButtonMenuItem -> item.isSelected
        else -> null
    }

private fun itemPaths(
    nodes: List<MenuNode>,
    parentPath: List<String>,
): List<Pair<List<String>, JMenuItem>> =
    nodes.flatMap { node ->
        val path = parentPath + node.name
        listOf(path to node.item) + itemPaths(node.children, path)
    }
