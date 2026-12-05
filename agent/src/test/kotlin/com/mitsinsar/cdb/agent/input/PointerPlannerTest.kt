package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val ANSWER_DEADLINE_NANOS = 0L

class PointerPlannerTest {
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
        val planner = PointerPlanner(readerOf(cutShortRead), noScreenMenuBars, noShowingWindows)

        val plan = planner.plan(PickedTarget(textTarget("Settings")), window = null, ANSWER_DEADLINE_NANOS)

        assertEquals(PointerPlan.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), plan)
    }

    @Test
    fun `refuses with the closest names when no element matches in a complete walk`() {
        val planner = PointerPlanner(readerOf(completeRead), noScreenMenuBars, noShowingWindows)

        val plan = planner.plan(PickedTarget(textTarget("Sav")), window = null, ANSWER_DEADLINE_NANOS)

        assertEquals(PointerPlan.Refused(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT)), plan)
    }

    @Test
    fun `refuses with a timeout when no element has the tag in a walk that was cut short`() {
        val planner = PointerPlanner(readerOf(cutShortRead), noScreenMenuBars, noShowingWindows)
        val target = TapTarget.ByTag("save", index = null)

        val plan = planner.plan(PickedTarget(target), window = null, ANSWER_DEADLINE_NANOS)

        assertEquals(PointerPlan.Refused(AgentError.Timeout(PARTIAL_TREE_MESSAGE)), plan)
    }

    @Test
    fun `asks to read again when no element matches while compose announces a focus change`() {
        val planner =
            PointerPlanner(
                readerOf(completeRead.copy(isFocusBeingAnnounced = true)),
                noScreenMenuBars,
                noShowingWindows,
            )

        val plan = planner.plan(PickedTarget(textTarget("Settings")), window = null, ANSWER_DEADLINE_NANOS)

        assertEquals(PointerPlan.FocusBeingAnnounced, plan)
    }

    @Test
    fun `names the gesture neutrally when a point needs one window`() {
        val twoWindows = completeRead.copy(windows = listOf(windowOf(namedNode("Save")), windowOf(namedNode("Open"))))
        val planner = PointerPlanner(readerOf(twoWindows), noScreenMenuBars, noShowingWindows)

        val plan = planner.plan(PickedTarget(TapTarget.At(1.0, 2.0)), window = null, ANSWER_DEADLINE_NANOS)

        val message = ((plan as PointerPlan.Refused).error as AgentError.BadRequest).message
        assertTrue(message.startsWith("Pointing at 1,2 needs"), message)
    }

    @Test
    fun `refuses with the closest titles when no window matches for the window centre`() {
        val planner =
            PointerPlanner(readerOf(WindowRead.NoWindowMatches(listOf("Settings"))), noScreenMenuBars, noShowingWindows)

        val plan = planner.planWindowCentre(WindowSelector.ByTitle("Setings"), ANSWER_DEADLINE_NANOS)

        assertEquals(PointerPlan.Refused(AgentError.NotFound(listOf("Settings"), MissingSubject.WINDOW)), plan)
    }

    @Test
    fun `refuses with the closest names when the start of a pair has no match`() {
        val planner = PointerPlanner(readerOf(completeRead), noScreenMenuBars, noShowingWindows)
        val ends = PointerEnds(PickedTarget(textTarget("Sav")), PickedTarget(TapTarget.At(1.0, 2.0)))

        val plan = planner.planPair(ends, window = null, ANSWER_DEADLINE_NANOS)

        assertEquals(PointerPairPlan.Refused(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT)), plan)
    }

    private fun textTarget(text: String) = TapTarget.ByText(text, TextMatch.EXACT, index = null)

    private fun readerOf(windowRead: WindowRead) = TreeReader { _, _ -> windowRead }
}
