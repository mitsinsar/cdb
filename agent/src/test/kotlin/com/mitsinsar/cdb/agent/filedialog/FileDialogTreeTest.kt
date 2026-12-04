package com.mitsinsar.cdb.agent.filedialog

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FileDialogTreeTest {
    @Test
    fun `reads a file dialog as a marked tree without children`() {
        val tree = fileDialogTree(index = 2, title = "Open sample")

        assertTrue(tree.isFileDialog)
        assertEquals(2, tree.index)
        assertEquals("Open sample", tree.title)
        assertEquals(emptyList<Any>(), tree.root.children)
    }
}
