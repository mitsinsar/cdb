package dev.cdb.protocol.tree

import dev.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TreeWireTest {
    @Test
    fun `writes every field of a ui node with its contract name`() {
        assertEquals(FULL_NODE_JSON, fullWireNode.toJsonObject().toJsonText())
    }

    @Test
    fun `writes a ui node without its absent fields`() {
        assertEquals(BARE_NODE_JSON, bareWireNode.toJsonObject().toJsonText())
    }

    @Test
    fun `writes a ui node's children inside it`() {
        val parent = bareWireNode.copy(children = listOf(bareWireNode))

        val expected = BARE_NODE_JSON.replace(""""children":[]""", """"children":[$BARE_NODE_JSON]""")
        assertEquals(expected, parent.toJsonObject().toJsonText())
    }

    @Test
    fun `writes a flat ui node without its children`() {
        val parent = bareWireNode.copy(children = listOf(bareWireNode))

        assertEquals(BARE_NODE_JSON, UiNodeCodec.encodeFlatObject(parent).toJsonText())
    }

    @Test
    fun `writes a window tree with its contract names`() {
        val window = WindowTree(index = 0, title = "Main", root = bareWireNode)

        assertEquals("""{"index":0,"title":"Main","root":$BARE_NODE_JSON}""", window.toJsonObject().toJsonText())
    }
}
