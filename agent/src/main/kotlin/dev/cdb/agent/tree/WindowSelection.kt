package dev.cdb.agent.tree

import dev.cdb.protocol.request.WindowSelector
import java.awt.Dialog
import java.awt.Frame
import java.awt.Window

internal fun indexShowingWindows(windows: List<Window>): List<IndexedValue<Window>> =
    windows.filter { window -> window.isShowing }.withIndex().toList()

internal fun selectWindows(
    windows: List<IndexedValue<Window>>,
    selector: WindowSelector?,
): List<IndexedValue<Window>> =
    when (selector) {
        null -> windows
        is WindowSelector.ByTitle -> windows.filter { window -> titleOf(window.value) == selector.title }
        is WindowSelector.ByIndex -> windows.filter { window -> window.index == selector.index }
    }

internal fun titleOf(window: Window): String =
    when (window) {
        is Frame -> window.title.orEmpty()
        is Dialog -> window.title.orEmpty()
        else -> ""
    }
