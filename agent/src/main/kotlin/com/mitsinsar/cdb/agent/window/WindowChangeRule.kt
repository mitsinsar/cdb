package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.protocol.request.WindowChange
import com.mitsinsar.cdb.protocol.response.WindowRefusal
import com.mitsinsar.cdb.protocol.window.WindowKind

internal fun refusalFor(
    change: WindowChange,
    window: WindowHandle,
): WindowRefusal? =
    when (change) {
        is WindowChange.Move, is WindowChange.Resize -> null
        is WindowChange.Close -> WindowRefusal.FILE_DIALOG.takeIf { window.fileDialog != null }
        WindowChange.Minimise -> minimiseRefusalFor(window)
        WindowChange.Restore -> notAFrameRefusalFor(window)
        WindowChange.Focus -> WindowRefusal.NOT_FOCUSABLE.takeUnless { window.isFocusable }
    }

private fun minimiseRefusalFor(window: WindowHandle): WindowRefusal? {
    if (window.kind != WindowKind.FRAME) return WindowRefusal.NOT_A_FRAME
    if (!window.canMinimise) return WindowRefusal.STATE_NOT_SUPPORTED
    return null
}

private fun notAFrameRefusalFor(window: WindowHandle): WindowRefusal? =
    WindowRefusal.NOT_A_FRAME.takeUnless { window.kind == WindowKind.FRAME }
