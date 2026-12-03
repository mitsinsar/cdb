package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.request.WindowSelector
import java.awt.Dialog
import java.awt.Frame
import java.awt.Window

internal sealed interface WindowSelection {
    data class Selected(
        val windows: List<IndexedValue<Window>>,
    ) : WindowSelection

    data class NoMatch(
        val showingTitles: List<String>,
    ) : WindowSelection
}

internal fun indexShowingWindows(windows: List<Window>): List<IndexedValue<Window>> =
    windows.filter { window -> window.isShowing }.withIndex().toList()

internal fun findShowingWindow(index: Int): Window? =
    indexShowingWindows(Window.getWindows().toList()).firstOrNull { window -> window.index == index }?.value

internal fun selectWindows(
    windows: List<IndexedValue<Window>>,
    selector: WindowSelector?,
): WindowSelection {
    if (selector == null) return WindowSelection.Selected(windows)
    val matches = windows.filter { window -> isWindowSelectedBy(selector, window.index, titleOf(window.value)) }
    if (matches.isEmpty()) return WindowSelection.NoMatch(windows.map { window -> titleOf(window.value) })
    return WindowSelection.Selected(matches)
}

internal fun titleOf(window: Window): String =
    when (window) {
        is Frame -> window.title.orEmpty()
        is Dialog -> window.title.orEmpty()
        else -> ""
    }
