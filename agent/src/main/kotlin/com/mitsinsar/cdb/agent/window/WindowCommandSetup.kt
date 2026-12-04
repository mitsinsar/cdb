package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.dialog.FileDialogFiles
import com.mitsinsar.cdb.agent.edt.EdtRunner
import java.awt.AWTEvent

internal data class WindowCommandSetup(
    val edtRunner: EdtRunner,
    val settle: WindowSettle,
    val clock: WindowWaitClock,
    val post: (AWTEvent) -> Unit,
    val fileDialogFiles: FileDialogFiles,
)
