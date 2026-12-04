package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.filedialog.FileDialogFiles
import java.awt.AWTEvent

internal data class WindowCommandSetup(
    val edtRunner: EdtRunner,
    val settle: WindowSettle,
    val clock: WindowWaitClock,
    val post: (AWTEvent) -> Unit,
    val fileDialogFiles: FileDialogFiles,
)

internal fun WindowCommandSetup.showingWindows(): List<WindowHandle> = showingWindowHandles(post, fileDialogFiles)
