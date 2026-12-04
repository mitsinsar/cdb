package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class NotFoundDescriptionTest {
    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val tapSave = Command.Tap(TapTarget.ByText("Save", TextMatch.EXACT, index = null), null)

    @Test
    fun `names the windows showing when no file dialog is open`() {
        val error = AgentError.NotFound(listOf("Main", "Settings"), MissingSubject.FILE_DIALOG)

        val message = describeNotFound(NotFoundRefusal(notes, Command.Dump(null), error), CLI_FLAG_NAMES)

        assertEquals("No file dialog open in Notes (pid 101). Showing: \"Main\", \"Settings\"", message)
    }

    @Test
    fun `adds the dialog hint on the next line when the miss is inside a file dialog`() {
        val error = AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)

        val message = describeNotFound(NotFoundRefusal(notes, tapSave, error), CLI_FLAG_NAMES)

        val expected =
            "No element \"Save\" in Notes (pid 101).\n" +
                "The window is a native file dialog; cdb cannot read inside it. " +
                "Answer it with cdb dialog choose <path> or cdb dialog cancel."
        assertEquals(expected, message)
    }

    @Test
    fun `says no element has focus when keys with no element named meet a file dialog`() {
        val error = AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)
        val pressEscape = Command.Key(listOf(KeyPress(KeyName.ESCAPE)), target = null, window = null)

        val message = describeNotFound(NotFoundRefusal(notes, pressEscape, error), CLI_FLAG_NAMES)

        val expected =
            "No focused element in Notes (pid 101).\n" +
                "The window is a native file dialog; cdb cannot read inside it. " +
                "Answer it with cdb dialog choose <path> or cdb dialog cancel."
        assertEquals(expected, message)
    }

    @Test
    fun `names the path and the closest entries when a menu entry is missing`() {
        val error = AgentError.NotFound(listOf("Work", "Export…"), MissingSubject.MENU)
        val invoke = Command.InvokeMenu(null, listOf("View", "Wrk"))

        val message = describeNotFound(NotFoundRefusal(notes, invoke, error), CLI_FLAG_NAMES)

        assertEquals("No menu entry \"View > Wrk\" in Notes (pid 101). Closest: \"Work\", \"Export…\"", message)
    }

    @Test
    fun `says there is no menu bar when no closest names come with a menu miss`() {
        val error = AgentError.NotFound(emptyList(), MissingSubject.MENU)

        val message = describeNotFound(NotFoundRefusal(notes, Command.ListMenu(null), error), CLI_FLAG_NAMES)

        assertEquals("No menu bar in Notes (pid 101)", message)
    }

    @Test
    fun `adds no hint when the miss is not inside a file dialog`() {
        val error = AgentError.NotFound(emptyList())

        val message = describeNotFound(NotFoundRefusal(notes, tapSave, error), CLI_FLAG_NAMES)

        assertEquals("No element \"Save\" in Notes (pid 101).", message)
    }

    @Test
    fun `says it waited when the element is still missing`() {
        val error = AgentError.NotFound(listOf("Saved"))

        val message =
            describeNotFound(NotFoundRefusal(notes, tapSave.copy(targetWaitMs = 2_000), error), CLI_FLAG_NAMES)

        assertEquals("No element \"Save\" in Notes (pid 101) after waiting 2s. Closest: \"Saved\"", message)
    }

    @Test
    fun `does not mention waiting with --wait 0`() {
        val error = AgentError.NotFound(listOf("Saved"))

        val message = describeNotFound(NotFoundRefusal(notes, tapSave, error), CLI_FLAG_NAMES)

        assertEquals("No element \"Save\" in Notes (pid 101). Closest: \"Saved\"", message)
    }

    @Test
    fun `prints a wait under a second in milliseconds`() {
        val error = AgentError.NotFound(emptyList())
        val typeIntoSearch =
            Command.Type("hi", TapTarget.ByTag("search", index = null), window = null, targetWaitMs = 500)

        val message = describeNotFound(NotFoundRefusal(notes, typeIntoSearch, error), CLI_FLAG_NAMES)

        assertEquals("No element tagged \"search\" in Notes (pid 101) after waiting 500ms.", message)
    }

    @Test
    fun `says it waited when the named window is still missing`() {
        val error = AgentError.NotFound(listOf("Main"), MissingSubject.WINDOW)
        val tapInPrefs = tapSave.copy(window = WindowSelector.ByTitle("Prefs"), targetWaitMs = 2_000)

        val message = describeNotFound(NotFoundRefusal(notes, tapInPrefs, error), CLI_FLAG_NAMES)

        assertEquals("No window \"Prefs\" in Notes (pid 101) after waiting 2s. Closest: \"Main\"", message)
    }

    @Test
    fun `says it waited when no window is showing`() {
        val error = AgentError.NotFound(emptyList(), MissingSubject.WINDOW)

        val message =
            describeNotFound(NotFoundRefusal(notes, tapSave.copy(targetWaitMs = 2_000), error), CLI_FLAG_NAMES)

        assertEquals("No window of Notes (pid 101) is showing after waiting 2s.", message)
    }

    @Test
    fun `does not mention waiting for a numbered element`() {
        val error = AgentError.NotFound(emptyList())
        val element = MarkedElement("push button", "Save", null, 0, Bounds(0.0, 0.0, 10.0, 10.0))
        val tapMark = Command.Tap(TapTarget.ByMark(3, element), window = null, targetWaitMs = 2_000)

        val message = describeNotFound(NotFoundRefusal(notes, tapMark, error), CLI_FLAG_NAMES)

        assertFalse(message.contains("waiting"), message)
    }
}
