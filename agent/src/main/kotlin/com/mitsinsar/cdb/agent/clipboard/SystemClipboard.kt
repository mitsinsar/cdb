package com.mitsinsar.cdb.agent.clipboard

import java.awt.Toolkit
import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.Transferable

internal interface SystemClipboard {
    fun contents(): Transferable?

    fun replace(contents: Transferable)
}

internal class AwtSystemClipboard : SystemClipboard {
    private val clipboard: Clipboard by lazy { Toolkit.getDefaultToolkit().systemClipboard }

    override fun contents(): Transferable? = clipboard.getContents(null)

    override fun replace(contents: Transferable) {
        clipboard.setContents(contents, null)
    }
}
