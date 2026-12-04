package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.filedialog.FileDialogAnswer
import com.mitsinsar.cdb.agent.filedialog.FilesUpdate
import com.mitsinsar.cdb.agent.window.DescribedWindow

internal fun answerAndFocusOwner(
    window: DescribedWindow,
    answer: FileDialogAnswer,
): FilesUpdate {
    val update = window.handle.answerFileDialog(answer)
    window.handle.owner?.bringToFrontAndFocus()
    return update
}
