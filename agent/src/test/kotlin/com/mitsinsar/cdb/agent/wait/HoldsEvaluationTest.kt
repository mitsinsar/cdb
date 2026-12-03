package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HoldsEvaluationTest {
    private val unchecked = namedNode("Remember")
    private val checked = unchecked.copy(states = unchecked.states + NodeState.CHECKED)
    private val isChecked = ElementCheck.HasState(NodeState.CHECKED, isExpected = true)

    @Test
    fun `meets holds with the element once the check passes`() {
        val evaluation = evaluate(isChecked, snapshotOf(checked))

        assertEquals(WaitEvaluation.Met(WaitOutcome.Found(checked)), evaluation)
    }

    @Test
    fun `is not yet met while the check fails`() {
        val evaluation = evaluate(isChecked, snapshotOf(unchecked))

        assertEquals(WaitEvaluation.NotYet(emptyList()), evaluation)
    }

    @Test
    fun `offers the closest names when no element matches`() {
        val evaluation = evaluate(isChecked, snapshotOf(namedNode("Rememer")))

        assertEquals(WaitEvaluation.NotYet(listOf("Rememer")), evaluation)
    }

    @Test
    fun `is not yet met for gone on a cut-short tree`() {
        val evaluation = evaluate(ElementCheck.Gone, snapshotOf(namedNode("Other"), isComplete = false))

        assertEquals(WaitEvaluation.NotYet(emptyList()), evaluation)
    }

    @Test
    fun `answers ambiguous when two elements match a state check`() {
        val evaluation = evaluate(isChecked, snapshotOf(unchecked, unchecked))

        val ambiguous = AgentError.Ambiguous(listOf(unchecked, unchecked))
        assertEquals(WaitEvaluation.Error(ambiguous), evaluation)
    }

    private fun snapshotOf(
        vararg nodes: UiNode,
        isComplete: Boolean = true,
    ) = WaitSnapshot(listOf(windowOf(*nodes)), isComplete, edtNanos = 0L)

    private fun evaluate(
        check: ElementCheck,
        snapshot: WaitSnapshot,
    ): WaitEvaluation = evaluate(WaitCondition.Holds(textTarget("Remember"), check), snapshot, baseline = null)
}
