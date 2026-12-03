package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.MASKED_VALUE
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val PASSWORD_ROLE = "password text"
private const val TYPED_PASSWORD = "hunter2"

class WaitPasswordMaskingTest {
    private val passwordField = namedNode("Password").copy(role = PASSWORD_ROLE, value = TYPED_PASSWORD)

    @Test
    fun `masks the value of a password field it found`() {
        val evaluation = evaluate(WaitCondition.Appears(textTarget("Password")), snapshotOf(passwordField), null)

        val found = (evaluation as WaitEvaluation.Met).outcome as WaitOutcome.Found
        assertEquals(MASKED_VALUE, found.node.value)
    }

    @Test
    fun `masks the value of a password field that changed`() {
        val edited = passwordField.copy(value = "hunter3")
        val condition = WaitCondition.Changes(textTarget("Password"))

        val evaluation = evaluate(condition, snapshotOf(edited), changeSnapshotOf(passwordField))

        val changed = (evaluation as WaitEvaluation.Met).outcome as WaitOutcome.Changed
        assertEquals(MASKED_VALUE, changed.node.value)
    }

    @Test
    fun `masks the values of password fields that make a changes wait ambiguous`() {
        val condition = WaitCondition.Changes(textTarget("Password"))

        val evaluation = evaluate(condition, snapshotOf(passwordField, passwordField), baseline = null)

        val ambiguous = (evaluation as WaitEvaluation.Error).error as AgentError.Ambiguous
        assertEquals(listOf(MASKED_VALUE, MASKED_VALUE), ambiguous.matches.map { match -> match.value })
    }

    private fun snapshotOf(vararg nodes: UiNode): WaitSnapshot =
        WaitSnapshot(listOf(windowOf(*nodes)), isComplete = true, edtNanos = 0L)
}
