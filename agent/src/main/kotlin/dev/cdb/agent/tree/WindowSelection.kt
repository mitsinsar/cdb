package dev.cdb.agent.tree

import dev.cdb.protocol.request.WindowSelector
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
    val matches = windows.filter { window -> isSelectedBy(window, selector) }
    if (matches.isEmpty()) return WindowSelection.NoMatch(windows.map { window -> titleOf(window.value) })
    return WindowSelection.Selected(matches)
}

internal fun titleOf(window: Window): String =
    when (window) {
        is Frame -> window.title.orEmpty()
        is Dialog -> window.title.orEmpty()
        else -> ""
    }

private fun isSelectedBy(
    window: IndexedValue<Window>,
    selector: WindowSelector,
): Boolean =
    when (selector) {
        is WindowSelector.ByTitle -> titleOf(window.value) == selector.title
        is WindowSelector.ByIndex -> window.index == selector.index
    }
