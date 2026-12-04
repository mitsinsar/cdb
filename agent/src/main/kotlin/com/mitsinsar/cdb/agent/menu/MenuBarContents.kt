package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.protocol.menu.MenuEntry
import javax.swing.JMenuItem

internal class MenuBarContents(
    val menus: List<MenuEntry>,
    private val itemsByPath: Map<List<String>, JMenuItem>,
) {
    fun itemAt(path: List<String>): JMenuItem = itemsByPath.getValue(path)
}
