package com.mitsinsar.cdb.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.ClipboardOwner
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable

private const val DEVELOPER_TEXT = "the developer's own text"

class DeveloperClipboardTest {
    private class RecordingClipboard(
        private val contentsOnSave: () -> Transferable?,
    ) : Clipboard("test") {
        var written: Transferable? = null

        override fun getContents(requestor: Any?): Transferable? = contentsOnSave()

        override fun setContents(
            contents: Transferable,
            owner: ClipboardOwner?,
        ) {
            written = contents
        }
    }

    private val unreadableFlavours =
        object : Transferable {
            override fun getTransferDataFlavors(): Array<DataFlavor> = error("the owner went away")

            override fun isDataFlavorSupported(flavor: DataFlavor) = false

            override fun getTransferData(flavor: DataFlavor): Any = error("not asked for")
        }

    @Test
    fun `leaves the clipboard alone when it could not be read`() {
        val clipboard = RecordingClipboard { error("the clipboard is busy") }
        val developerClipboard = DeveloperClipboard(clipboard)

        assertThrows<IllegalStateException> { developerClipboard.save() }
        developerClipboard.restore()

        assertNull(clipboard.written)
    }

    @Test
    fun `leaves the clipboard alone when its flavours could not be read`() {
        val clipboard = RecordingClipboard { unreadableFlavours }
        val developerClipboard = DeveloperClipboard(clipboard)

        assertThrows<IllegalStateException> { developerClipboard.save() }
        developerClipboard.restore()

        assertNull(clipboard.written)
    }

    @Test
    fun `restores an empty clipboard as empty text`() {
        val clipboard = RecordingClipboard { null }
        val developerClipboard = DeveloperClipboard(clipboard)

        developerClipboard.save()
        developerClipboard.restore()

        assertEquals("", clipboard.written?.getTransferData(DataFlavor.stringFlavor))
    }

    @Test
    fun `restores the text it saved`() {
        val clipboard = RecordingClipboard { StringSelection(DEVELOPER_TEXT) }
        val developerClipboard = DeveloperClipboard(clipboard)

        developerClipboard.save()
        developerClipboard.restore()

        assertEquals(DEVELOPER_TEXT, clipboard.written?.getTransferData(DataFlavor.stringFlavor))
    }
}
