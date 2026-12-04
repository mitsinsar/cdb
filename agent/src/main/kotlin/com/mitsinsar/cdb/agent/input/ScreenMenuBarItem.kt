package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.findHiddenMenuBarMatches
import com.mitsinsar.cdb.agent.tree.menuBarPathTo
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.WindowTree

private const val PATH_SEPARATOR = " "

internal fun interface ScreenMenuBars {
    fun hasScreenMenuBar(windowIndex: Int): Boolean
}

internal fun screenMenuBarRefusal(
    windows: List<WindowTree>,
    target: TapTarget,
    screenMenuBars: ScreenMenuBars,
): PointerPlan.Refused? {
    val item =
        findHiddenMenuBarMatches(windows, target).firstOrNull { node ->
            screenMenuBars.hasScreenMenuBar(node.windowIndex)
        } ?: return null
    return PointerPlan.Refused(AgentError.BadRequest(screenMenuBarItemText(menuBarPathTo(windows, item))))
}

private fun screenMenuBarItemText(path: List<String>): String {
    val quotedPath = path.joinToString(PATH_SEPARATOR) { name -> "\"$name\"" }
    return "\"${path.last()}\" is in the macOS menu bar; use cdb menu $quotedPath"
}
