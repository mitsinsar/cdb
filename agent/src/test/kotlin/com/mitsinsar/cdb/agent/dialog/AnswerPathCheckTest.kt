package com.mitsinsar.cdb.agent.dialog

import com.mitsinsar.cdb.protocol.window.FileDialogInfo
import com.mitsinsar.cdb.protocol.window.FileDialogMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

private const val TITLE = "Open"

private val work = absoluteTestPath("work")
private val fileA = absoluteTestPath("work", "a.txt")
private val fileB = absoluteTestPath("work", "b.txt")
private val missingFile = absoluteTestPath("work", "missing.txt")
private val missingFolder = absoluteTestPath("nowhere")
private val fileInMissingFolder = absoluteTestPath("nowhere", "a.txt")

class AnswerPathCheckTest {
    private val openOne = FileDialogInfo(FileDialogMode.OPEN, directory = null, file = null, allowsSeveral = false)
    private val openSeveral = openOne.copy(allowsSeveral = true)
    private val save = openOne.copy(mode = FileDialogMode.SAVE)
    private val facts = FakePathFacts(files = setOf(fileA, fileB), folders = setOf(work))

    @Test
    fun `refuses a relative path`() {
        val problem = AnswerPathCheck(openOne, TITLE).problemWith(readPaths(listOf("a.txt"), facts))

        assertEquals("Paths must be absolute: a.txt", problem)
    }

    @Test
    fun `refuses a missing file for an open dialog`() {
        val problem = AnswerPathCheck(openOne, TITLE).problemWith(readPaths(listOf(missingFile), facts))

        assertEquals("No file at $missingFile", problem)
    }

    @Test
    fun `accepts a folder for an open dialog`() {
        assertNull(AnswerPathCheck(openOne, TITLE).problemWith(readPaths(listOf(work), facts)))
    }

    @Test
    fun `refuses a save path whose folder is missing`() {
        val problem = AnswerPathCheck(save, "Save").problemWith(readPaths(listOf(fileInMissingFolder), facts))

        assertEquals("No folder $missingFolder for \"Save\"", problem)
    }

    @Test
    fun `accepts saving over an existing file`() {
        assertNull(AnswerPathCheck(save, "Save").problemWith(readPaths(listOf(fileA), facts)))
    }

    @Test
    fun `refuses several paths when the dialog takes one`() {
        val problem =
            AnswerPathCheck(
                openOne,
                TITLE,
            ).problemWith(readPaths(listOf(fileA, fileB), facts))

        assertEquals("\"Open\" takes one file; got 2", problem)
    }

    @Test
    fun `accepts several paths when the dialog allows several`() {
        assertNull(
            AnswerPathCheck(openSeveral, TITLE).problemWith(readPaths(listOf(fileA, fileB), facts)),
        )
    }
}
