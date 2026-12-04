package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FocusOwnerTest {
    private val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)

    @Test
    fun `refuses with a timeout when nothing is focused in a walk that was cut short`() {
        val partialRead =
            WindowRead.Windows(
                listOf(windowOf(namedNode("Save"))),
                hasTestTags = true,
                isComplete = false,
                isFocusBeingAnnounced = false,
            )
        val focusOwner = focusOwnerReading { _, _ -> partialRead }

        val lookup = focusOwner.find(FocusRequest(target = null, window = null, NO_FOCUS_TO_TYPE_MESSAGE))

        assertEquals(FocusLookup.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), lookup)
    }

    @Test
    fun `points at the file dialog when nothing is focused and a file dialog was read`() {
        val fileDialog = windowOf().copy(index = 1, isFileDialog = true)
        val read = WindowRead.Windows(listOf(windowOf(namedNode("Save")), fileDialog), true, true, false)
        val focusOwner = focusOwnerReading { _, _ -> read }

        val lookup = focusOwner.find(FocusRequest(target = null, window = null, NO_FOCUS_TO_PRESS_MESSAGE))

        val expected = AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)
        assertEquals(FocusLookup.Refused(expected), lookup)
    }

    @Test
    fun `refuses with the no focus message when nothing is focused and no file dialog was read`() {
        val read = WindowRead.Windows(listOf(windowOf(namedNode("Save"))), true, true, false)
        val focusOwner = focusOwnerReading { _, _ -> read }

        val lookup = focusOwner.find(FocusRequest(target = null, window = null, NO_FOCUS_TO_PRESS_MESSAGE))

        assertEquals(FocusLookup.Refused(AgentError.BadRequest(NO_FOCUS_TO_PRESS_MESSAGE)), lookup)
    }

    private fun focusOwnerReading(treeReader: TreeReader): FocusOwner {
        val noEvents = PointerEvents({ error("No pointer event is expected") }, nowMillis = { 0L })
        val targetPointer = TargetPointer(PointerPlanner(treeReader), noEvents)
        val recompositionWait = RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {})
        val announcementRetry = FocusAnnouncementRetry(System::nanoTime, sleepNanos = {})
        val edtTargetPointer = EdtTargetPointer(edtRunner, targetPointer, announcementRetry)
        return FocusOwner(edtRunner, treeReader, SettledClick(edtTargetPointer, recompositionWait))
    }
}
