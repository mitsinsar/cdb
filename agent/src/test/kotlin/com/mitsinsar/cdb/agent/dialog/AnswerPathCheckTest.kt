package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

private const val TITLE = "Open"

class AnswerPathCheckTest {
    private val openOne = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = false)
    private val openSeveral = openOne.copy(allowsSeveral = true)
    private val save = openOne.copy(mode = FileDialogMode.SAVE)
    private val facts = FakePathFacts(files = setOf("/work/a.txt", "/work/b.txt"), folders = setOf("/work"))

    @Test
    fun `refuses a relative path`() {
        val problem = AnswerPathCheck(openOne, TITLE, facts).problemWith(listOf("a.txt"))

        assertEquals("Paths must be absolute: a.txt", problem)
    }

    @Test
    fun `refuses a missing file for an open dialog`() {
        val problem = AnswerPathCheck(openOne, TITLE, facts).problemWith(listOf("/work/missing.txt"))

        assertEquals("No file at /work/missing.txt", problem)
    }

    @Test
    fun `accepts a folder for an open dialog`() {
        assertNull(AnswerPathCheck(openOne, TITLE, facts).problemWith(listOf("/work")))
    }

    @Test
    fun `refuses a save path whose folder is missing`() {
        val problem = AnswerPathCheck(save, "Save", facts).problemWith(listOf("/nowhere/a.txt"))

        assertEquals("No folder /nowhere for \"Save\"", problem)
    }

    @Test
    fun `accepts saving over an existing file`() {
        assertNull(AnswerPathCheck(save, "Save", facts).problemWith(listOf("/work/a.txt")))
    }

    @Test
    fun `refuses several paths when the dialog takes one`() {
        val problem = AnswerPathCheck(openOne, TITLE, facts).problemWith(listOf("/work/a.txt", "/work/b.txt"))

        assertEquals("\"Open\" takes one file; got 2", problem)
    }

    @Test
    fun `accepts several paths when the dialog allows several`() {
        assertNull(AnswerPathCheck(openSeveral, TITLE, facts).problemWith(listOf("/work/a.txt", "/work/b.txt")))
    }
}
