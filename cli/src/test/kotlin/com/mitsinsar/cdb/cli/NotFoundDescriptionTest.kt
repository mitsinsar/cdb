package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import org.junit.jupiter.api.Assertions.assertEquals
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
    fun `adds no hint when the miss is not inside a file dialog`() {
        val error = AgentError.NotFound(emptyList())

        val message = describeNotFound(NotFoundRefusal(notes, tapSave, error), CLI_FLAG_NAMES)

        assertEquals("No element \"Save\" in Notes (pid 101).", message)
    }
}
