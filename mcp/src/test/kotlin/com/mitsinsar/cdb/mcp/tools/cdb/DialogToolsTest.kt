package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

private val firstPath = File(System.getProperty("java.io.tmpdir"), "a.txt").absolutePath
private val secondPath = File(System.getProperty("java.io.tmpdir"), "b.txt").absolutePath

class DialogToolsTest {
    private val tools = FakeCdbTools()

    @Test
    fun `passes the app, window and paths to dialog-choose`() {
        tools.call(
            "dialog-choose",
            """{"app":"Notes","window":"Open","paths":[${jsonOf(firstPath)},${jsonOf(secondPath)}]}""",
        )

        val expected = DialogChooseRequest(app = "Notes", window = "Open", paths = listOf(firstPath, secondPath))
        assertEquals(listOf(expected), tools.requests)
    }

    @Test
    fun `refuses relative paths naming paths`() {
        val outcome = tools.call("dialog-choose", """{"paths":[${jsonOf(firstPath)},"notes.txt"]}""")

        assertEquals("\"paths\" must hold absolute paths; got notes.txt", invalidMessageOf(outcome))
        assertEquals(emptyList<Any>(), tools.requests)
    }

    @Test
    fun `requires paths`() {
        val outcome = tools.call("dialog-choose", "{}")

        assertEquals("\"paths\" is required.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses an empty list of paths`() {
        val outcome = tools.call("dialog-choose", """{"paths":[]}""")

        assertEquals("\"paths\" must not be empty.", invalidMessageOf(outcome))
    }

    @Test
    fun `refuses paths that are not strings`() {
        val outcome = tools.call("dialog-choose", """{"paths":[3]}""")

        assertEquals("\"paths\" must be an array of strings.", invalidMessageOf(outcome))
    }

    @Test
    fun `passes the app and window to dialog-cancel`() {
        tools.call("dialog-cancel", """{"app":"Notes","window":"Save as"}""")

        assertEquals(listOf(DialogCancelRequest(app = "Notes", window = "Save as")), tools.requests)
    }

    private fun jsonOf(path: String): String = JsonString(path).toJsonText()
}
