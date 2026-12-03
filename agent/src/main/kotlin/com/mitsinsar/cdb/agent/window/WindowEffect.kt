package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.request.WindowChange

internal fun applyEffect(
    window: WindowHandle,
    change: WindowChange,
) = when (change) {
    is WindowChange.Move -> window.moveTo(change.x, change.y)
    is WindowChange.Resize -> window.resizeTo(change.width, change.height)
    WindowChange.Minimise -> window.minimise()
    WindowChange.Restore -> window.restore()
    WindowChange.Focus -> window.bringToFrontAndFocus()
    is WindowChange.Close -> window.askToClose()
}
