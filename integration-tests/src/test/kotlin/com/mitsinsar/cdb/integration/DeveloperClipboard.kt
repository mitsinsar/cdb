package com.mitsinsar.cdb.integration

import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.Transferable

class DeveloperClipboard(
    private val clipboard: Clipboard,
) {
    private var savedContents: Transferable? = null

    fun save() {
        savedContents = savedCopyOf(clipboard.getContents(null))
    }

    // Only a successful save is put back, so a save that failed never writes over what the developer had.
    fun restore() {
        savedContents?.let { contents -> clipboard.setContents(contents, null) }
    }
}
