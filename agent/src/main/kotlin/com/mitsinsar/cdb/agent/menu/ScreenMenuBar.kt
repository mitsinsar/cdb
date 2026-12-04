package com.mitsinsar.cdb.agent.menu

import com.mitsinsar.cdb.agent.input.isMacOs
import com.mitsinsar.cdb.agent.input.osName
import com.mitsinsar.cdb.agent.tree.findShowingWindow
import com.mitsinsar.cdb.agent.window.menuBarOf
import javax.swing.JMenuBar

private const val USE_SCREEN_MENU_BAR_PROPERTY = "apple.laf.useScreenMenuBar"

internal fun isScreenMenuBar(
    menuBarShowingInWindow: Boolean,
    useScreenMenuBarProperty: String?,
    osName: String,
): Boolean {
    if (!menuBarShowingInWindow) return true
    return isMacOs(osName) && useScreenMenuBarProperty.toBoolean()
}

internal fun isScreenMenuBarNow(menuBar: JMenuBar): Boolean =
    isScreenMenuBar(menuBar.isShowing, System.getProperty(USE_SCREEN_MENU_BAR_PROPERTY), osName())

internal fun hasScreenMenuBar(windowIndex: Int): Boolean {
    val window = findShowingWindow(windowIndex) ?: return false
    val menuBar = menuBarOf(window) ?: return false
    return isScreenMenuBarNow(menuBar)
}
