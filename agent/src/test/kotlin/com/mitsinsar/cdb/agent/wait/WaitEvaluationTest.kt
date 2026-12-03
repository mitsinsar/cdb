package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class WaitEvaluationTest {
    private val saved = WaitCondition.Appears(textTarget("Saved"))

    @Test
    fun `meets appears with the first match`() {
        val evaluation = evaluate(saved, snapshotOf("Other", "Saved"), baseline = null)

        assertEquals(WaitEvaluation.Met(WaitOutcome.Found(namedNode("Saved"))), evaluation)
    }

    @Test
    fun `meets appears from a cut-short tree`() {
        val evaluation = evaluate(saved, snapshotOf("Saved", isComplete = false), baseline = null)

        assertInstanceOf(WaitEvaluation.Met::class.java, evaluation)
    }

    @Test
    fun `waits for the match at the index when one is given`() {
        val condition = WaitCondition.Appears(textTarget("Saved", index = 1))

        val evaluation = evaluate(condition, snapshotOf("Saved"), baseline = null)

        assertEquals(WaitEvaluation.NotYet(listOf("Saved")), evaluation)
    }

    @Test
    fun `offers the closest names when appears has no match`() {
        val evaluation = evaluate(saved, snapshotOf("Savd"), baseline = null)

        assertEquals(WaitEvaluation.NotYet(listOf("Savd")), evaluation)
    }

    @Test
    fun `meets gone when a complete tree has no match`() {
        val evaluation = evaluate(WaitCondition.Gone(textTarget("Saved")), snapshotOf("Other"), baseline = null)

        assertEquals(WaitEvaluation.Met(WaitOutcome.Gone), evaluation)
    }

    @Test
    fun `does not meet gone in a cut-short tree`() {
        val condition = WaitCondition.Gone(textTarget("Saved"))

        val evaluation = evaluate(condition, snapshotOf("Other", isComplete = false), baseline = null)

        assertEquals(WaitEvaluation.NotYet(emptyList()), evaluation)
    }

    @Test
    fun `does not meet gone while the element is still shown`() {
        val evaluation = evaluate(WaitCondition.Gone(textTarget("Saved")), snapshotOf("Saved"), baseline = null)

        assertEquals(WaitEvaluation.NotYet(emptyList()), evaluation)
    }

    @Test
    fun `starts watching the element's name, value and states for changes`() {
        val evaluation = evaluate(WaitCondition.Changes(textTarget("Saved")), snapshotOf("Saved"), baseline = null)

        assertEquals(WaitEvaluation.Watching(changeSnapshotOf(namedNode("Saved"))), evaluation)
    }

    @Test
    fun `refuses to watch an element that does not exist`() {
        val evaluation = evaluate(WaitCondition.Changes(textTarget("Saved")), snapshotOf("Savd"), baseline = null)

        assertEquals(WaitEvaluation.Error(AgentError.NotFound(listOf("Savd"))), evaluation)
    }

    @Test
    fun `refuses to watch several elements without an index`() {
        val evaluation =
            evaluate(WaitCondition.Changes(textTarget("Saved")), snapshotOf("Saved", "Saved"), baseline = null)

        assertInstanceOf(WaitEvaluation.Error::class.java, evaluation)
        assertInstanceOf(AgentError.Ambiguous::class.java, (evaluation as WaitEvaluation.Error).error)
    }

    @Test
    fun `meets changes when the name differs from the baseline`() {
        val node = namedNode("Saved").copy(testTag = "save")
        val renamed = node.copy(name = "Saved!")
        val snapshot = WaitSnapshot(listOf(windowOf(renamed)), isComplete = true, edtNanos = 0L)
        val condition = WaitCondition.Changes(TapTarget.ByTag("save", index = null))

        val evaluation = evaluate(condition, snapshot, changeSnapshotOf(node))

        assertEquals(WaitEvaluation.Met(WaitOutcome.Changed(renamed)), evaluation)
    }

    @Test
    fun `ignores a change of bounds`() {
        val node = namedNode("Saved")
        val moved = node.copy(bounds = node.bounds.copy(x = 50.0))
        val snapshot = WaitSnapshot(listOf(windowOf(moved)), isComplete = true, edtNanos = 0L)

        val evaluation = evaluate(WaitCondition.Changes(textTarget("Saved")), snapshot, changeSnapshotOf(node))

        assertEquals(WaitEvaluation.NotYet(emptyList()), evaluation)
    }

    @Test
    fun `meets changes when the value differs from the baseline`() {
        val node = namedNode("Saved")
        val edited = node.copy(value = "new")
        val snapshot = WaitSnapshot(listOf(windowOf(edited)), isComplete = true, edtNanos = 0L)

        val evaluation = evaluate(WaitCondition.Changes(textTarget("Saved")), snapshot, changeSnapshotOf(node))

        assertEquals(WaitEvaluation.Met(WaitOutcome.Changed(edited)), evaluation)
    }
}
