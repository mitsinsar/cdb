package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.menu.MenuEntry
import javax.swing.JMenuItem

internal class MenuBarContents(
    val menus: List<MenuEntry>,
    private val itemsByPath: Map<List<String>, JMenuItem>,
) {
    fun itemAt(path: List<String>): JMenuItem = itemsByPath.getValue(path)

    fun entryAt(path: List<String>): MenuEntry? = entryAt(menus, path)
}

private tailrec fun entryAt(
    level: List<MenuEntry>,
    path: List<String>,
): MenuEntry? {
    val name = path.firstOrNull() ?: return null
    val entry = level.firstOrNull { candidate -> candidate.name == name } ?: return null
    if (path.size == 1) return entry
    return entryAt(entry.children, path.drop(1))
}
