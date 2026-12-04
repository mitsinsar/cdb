package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowState

internal fun describeWindows(showing: List<WindowHandle>): List<DescribedWindow> =
    showing.mapIndexed { index, handle -> DescribedWindow(handle, describeWindow(handle, index, showing)) }

internal fun describeWindow(
    handle: WindowHandle,
    index: Int,
    showing: List<WindowHandle>,
): WindowInfo =
    WindowInfo(
        index = index,
        title = handle.title,
        kind = handle.kind,
        bounds = handle.bounds,
        scale = handle.scale,
        states = statesOf(handle),
        ownerIndex = ownerIndexOf(handle, showing),
        fileDialog = handle.fileDialog,
    )

private fun statesOf(handle: WindowHandle): List<WindowState> =
    listOfNotNull(
        WindowState.MINIMISED.takeIf { handle.isMinimised },
        WindowState.MAXIMISED.takeIf { handle.isMaximised },
        WindowState.FOCUSED.takeIf { handle.isFocused },
        WindowState.RESIZABLE.takeIf { handle.isResizable },
        WindowState.MODAL.takeIf { handle.isModal },
    )

private fun ownerIndexOf(
    handle: WindowHandle,
    showing: List<WindowHandle>,
): Int? {
    val owner = handle.owner ?: return null
    return showing.indexOf(owner).takeIf { index -> index >= 0 }
}
