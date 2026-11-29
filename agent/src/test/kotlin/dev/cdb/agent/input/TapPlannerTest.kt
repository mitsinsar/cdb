package dev.cdb.agent.input

import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.namedNode
import dev.cdb.agent.tree.windowOf
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val ANSWER_DEADLINE_NANOS = 0L

class TapPlannerTest {
    private val windows = listOf(windowOf(namedNode("Save")))
    private val completeRead =
        WindowRead.Windows(
            windows,
            hasTestTags = true,
            isComplete = true,
            isFocusBeingAnnounced = false,
        )
    private val cutShortRead = completeRead.copy(isComplete = false)

    @Test
    fun `refuses with a timeout when no element matches in a walk that was cut short`() {
        val planner = TapPlanner(readerOf(cutShortRead))

        val plan = planner.planTap(tapOn("Settings"), ANSWER_DEADLINE_NANOS)

        assertEquals(TapPlan.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), plan)
    }

    @Test
    fun `refuses with the closest names when no element matches in a complete walk`() {
        val planner = TapPlanner(readerOf(completeRead))

        val plan = planner.planTap(tapOn("Sav"), ANSWER_DEADLINE_NANOS)

        assertEquals(TapPlan.Refused(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT)), plan)
    }

    @Test
    fun `refuses with a timeout when no element has the tag in a walk that was cut short`() {
        val planner = TapPlanner(readerOf(cutShortRead))
        val tap = Command.Tap(TapTarget.ByTag("save", index = null), window = null)

        val plan = planner.planTap(tap, ANSWER_DEADLINE_NANOS)

        assertEquals(TapPlan.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), plan)
    }

    @Test
    fun `asks to read again when no element matches while compose announces a focus change`() {
        val planner = TapPlanner(readerOf(completeRead.copy(isFocusBeingAnnounced = true)))

        val plan = planner.planTap(tapOn("Settings"), ANSWER_DEADLINE_NANOS)

        assertEquals(TapPlan.FocusBeingAnnounced, plan)
    }

    private fun tapOn(text: String) = Command.Tap(TapTarget.ByText(text, TextMatch.EXACT, index = null), window = null)

    private fun readerOf(windowRead: WindowRead) = TreeReader { _, _ -> windowRead }
}
