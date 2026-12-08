package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FocusOwnerTest {
    private val connected = ClientLink { false }

    @Test
    fun `refuses with a timeout when nothing is focused in a walk that was cut short`() {
        val partialRead =
            WindowRead.Windows(
                listOf(windowOf(namedNode("Save"))),
                hasTestTags = true,
                isComplete = false,
                isFocusBeingAnnounced = false,
            )
        val focusOwner = focusOwnerOver { _, _ -> partialRead }

        val lookup = focusOwner.find(focusRequestWithoutTarget(NO_FOCUS_TO_TYPE_MESSAGE))

        assertEquals(FocusLookup.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), lookup)
    }

    @Test
    fun `points at the file dialog when nothing is focused and a file dialog was read`() {
        val fileDialog = windowOf().copy(index = 1, isFileDialog = true)
        val read = WindowRead.Windows(listOf(windowOf(namedNode("Save")), fileDialog), true, true, false)
        val focusOwner = focusOwnerOver { _, _ -> read }

        val lookup = focusOwner.find(focusRequestWithoutTarget(NO_FOCUS_TO_PRESS_MESSAGE))

        val expected = AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)
        assertEquals(FocusLookup.Refused(expected), lookup)
    }

    @Test
    fun `refuses with the no focus message when nothing is focused and no file dialog was read`() {
        val read = WindowRead.Windows(listOf(windowOf(namedNode("Save"))), true, true, false)
        val focusOwner = focusOwnerOver { _, _ -> read }

        val lookup = focusOwner.find(focusRequestWithoutTarget(NO_FOCUS_TO_PRESS_MESSAGE))

        assertEquals(FocusLookup.Refused(AgentError.BadRequest(NO_FOCUS_TO_PRESS_MESSAGE)), lookup)
    }

    @Test
    fun `does not wait for the focused element when no element is named`() {
        val treeReader = ScriptedTreeReader(listOf(WindowRead.NoWindowMatches(listOf("Settings"))))
        val targetWait = TargetWaitRequest(TEST_TARGET_WAIT_MS, connected)
        val request = FocusRequest(null, null, NO_FOCUS_TO_TYPE_MESSAGE, targetWait, scrollIntoView = true)

        focusOwnerOver(treeReader).find(request)

        assertEquals(1, treeReader.readCount)
    }

    @Test
    fun `reads the tree again when nothing has focus yet`() {
        val treeReader = ScriptedTreeReader(listOf(completeReadOf(namedNode("Search"))))

        focusOwnerOver(treeReader).find(focusRequestWithoutTarget(NO_FOCUS_TO_TYPE_MESSAGE))

        assertTrue(treeReader.readCount > 1, "Reads: ${treeReader.readCount}")
    }

    private fun focusRequestWithoutTarget(noFocusMessage: String) =
        FocusRequest(
            target = null,
            window = null,
            noFocusMessage,
            TargetWaitRequest(NO_TARGET_WAIT_MS, connected),
            scrollIntoView = true,
        )
}
