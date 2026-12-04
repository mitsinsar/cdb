package com.mitsinsar.cdb.protocol.tree

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.codec.decodeObject
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val ordinaryTree = WindowTree(index = 0, title = "Main", root = bareWireNode)

class WindowTreeCodecTest {
    @Test
    fun `writes isFileDialog only for a file dialog tree`() {
        val text = ordinaryTree.copy(isFileDialog = true).toJsonObject().toJsonText()

        assertEquals("""{"index":0,"title":"Main","root":$BARE_NODE_JSON,"isFileDialog":true}""", text)
    }

    @Test
    fun `reads a tree without isFileDialog as not a file dialog`() {
        val text = ordinaryTree.toJsonObject().toJsonText()

        val decoded = decodeObject(text) { reader -> reader.readWindowTree() }
        assertEquals(DecodeResult.Decoded(ordinaryTree), decoded)
    }
}
