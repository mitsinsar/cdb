package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeyToolTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes parsed keys with their specs`() {
        tools.call("key", """{"app":"Notes","keys":["tab","enter"],"onTag":"search"}""")

        val keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB)), RequestedKey("enter", KeyPress(KeyName.ENTER)))
        assertEquals(listOf(KeyRequest(app = "Notes", keys = keys, onTag = "search")), tools.requests)
    }

    @Test
    fun `passes role and regex with the element to press on`() {
        tools.call("key", """{"keys":["tab"],"on":"^Search","role":"text","regex":true}""")

        val keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB)))
        val expected = KeyRequest(keys = keys, on = "^Search", role = "text", regex = true)
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `reads an on mark`() {
        tools.call("key", """{"keys":["tab"],"onMark":2}""")

        val keys = listOf(RequestedKey("tab", KeyPress(KeyName.TAB)))
        assertEquals(listOf(KeyRequest(keys = keys, onMark = 2)), tools.requests)
    }

    @Test
    fun `rejects an unknown key spec as invalid params`() {
        val outcome = tools.call("key", """{"keys":["enter","hyper"]}""")

        assertEquals("\"keys[1]\": \"hyper\" is not a key.", invalidMessageOf(outcome))
        assertTrue(tools.requests.isEmpty())
    }

    @Test
    fun `requires at least one key`() {
        val outcome = tools.call("key", """{"keys":[]}""")

        assertEquals("\"keys\" must list at least one key.", invalidMessageOf(outcome))
    }

    @Test
    fun `requires the keys`() {
        val outcome = tools.call("key")

        assertEquals("\"keys\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `rejects keys that are not strings`() {
        val outcome = tools.call("key", """{"keys":"enter"}""")

        assertEquals("\"keys\" must be an array of strings.", invalidMessageOf(outcome))
    }
}
