package dev.cdb.agent.input

import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.tree.FocusAnnouncementRetry
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.namedNode
import dev.cdb.agent.tree.windowOf
import dev.cdb.agent.wait.RecomposerRead
import dev.cdb.protocol.response.AgentError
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

    private fun focusOwnerReading(treeReader: TreeReader): FocusOwner {
        val noEvents = PointerEvents({ error("No pointer event is expected") }, nowMillis = { 0L })
        val targetPointer = TargetPointer(PointerPlanner(treeReader), noEvents)
        val recompositionWait = RecompositionWait({ RecomposerRead.Unavailable }, System::nanoTime, sleepNanos = {})
        val announcementRetry = FocusAnnouncementRetry(System::nanoTime, sleepNanos = {})
        val edtTargetPointer = EdtTargetPointer(edtRunner, targetPointer, announcementRetry)
        return FocusOwner(edtRunner, treeReader, SettledClick(edtTargetPointer, recompositionWait))
    }
}
