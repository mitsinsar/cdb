package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.agent.window.DescribedWindow

internal fun focusOwnerOf(dialog: DescribedWindow) {
    dialog.handle.owner?.bringToFrontAndFocus()
}
