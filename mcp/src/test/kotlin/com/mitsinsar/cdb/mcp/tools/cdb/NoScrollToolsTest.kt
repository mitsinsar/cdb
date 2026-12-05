package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class NoScrollToolsTest {
    private val tools = FakeCdbTools()

    @Test
    fun `reads noScroll for tap`() {
        tools.call("tap", """{"text":"Save","noScroll":true}""")

        assertEquals(listOf(TapRequest(text = "Save", noScroll = true)), tools.requests)
    }

    @ParameterizedTest
    @ValueSource(strings = ["double-tap", "right-click", "hover"])
    fun `reads noScroll for a pointer gesture`(tool: String) {
        tools.call(tool, """{"text":"Save","noScroll":true}""")

        assertEquals(listOf(PointerGestureRequest(text = "Save", noScroll = true)), tools.requests)
    }

    @Test
    fun `reads noScroll for a long press`() {
        tools.call("long-press", """{"text":"Save","noScroll":true}""")

        val expected = LongPressRequest(PointerGestureRequest(text = "Save", noScroll = true))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads noScroll for a drag`() {
        tools.call("drag", """{"text":"Card","toTag":"done","noScroll":true}""")

        val expected = DragRequest(PointerGestureRequest(text = "Card", noScroll = true), toTag = "done")
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads noScroll for type`() {
        tools.call("type", """{"text":"hi","into":"Search","noScroll":true}""")

        assertEquals(listOf(TypeRequest(text = "hi", into = "Search", noScroll = true)), tools.requests)
    }

    @Test
    fun `reads noScroll for key`() {
        tools.call("key", """{"keys":["tab"],"on":"Search","noScroll":true}""")

        val keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB)))
        assertEquals(listOf(KeyRequest(keys = keys, on = "Search", noScroll = true)), tools.requests)
    }

    @Test
    fun `reads noScroll for paste`() {
        tools.call("paste", """{"text":"hi","into":"Search","noScroll":true}""")

        assertEquals(listOf(PasteRequest(text = "hi", into = "Search", noScroll = true)), tools.requests)
    }
}
