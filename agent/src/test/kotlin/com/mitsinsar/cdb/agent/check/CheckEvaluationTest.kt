package com.mitsinsar.cdb.agent.check

import com.mitsinsar.cdb.agent.tree.MASKED_VALUE
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.agent.tree.windowOf
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val PASSWORD_ROLE = "password text"

class CheckEvaluationTest {
    private val first = namedNode("Row 1")
    private val second = namedNode("Row 2")
    private val rows = TapTarget.ByText("Row", TextMatch.CONTAINS, index = null)

    @Test
    fun `passes exists on the first of several matches`() {
        val verdict = evaluate(ElementCheck.Exists, rows, first, second)

        assertEquals(CheckVerdict.Passed(first), verdict)
    }

    @Test
    fun `fails gone when an element matches`() {
        val verdict = evaluate(ElementCheck.Gone, rows, first, second)

        assertEquals(CheckVerdict.Failed(first), verdict)
    }

    @Test
    fun `passes gone when nothing matches on a complete read`() {
        val verdict = evaluate(ElementCheck.Gone, rows, namedNode("Settings"))

        assertEquals(CheckVerdict.Passed(null), verdict)
    }

    @Test
    fun `answers incomplete for gone on a partial read`() {
        val verdict =
            evaluateCheck(listOf(windowOf(namedNode("Settings"))), false, CheckRequest(rows, ElementCheck.Gone))

        assertEquals(CheckVerdict.Incomplete, verdict)
    }

    @Test
    fun `answers the closest names when nothing matches`() {
        val verdict = evaluate(ElementCheck.Exists, TapTarget.ByText("Row 3", TextMatch.EXACT, null), first, second)

        assertEquals(CheckVerdict.NotFound(listOf("Row 1", "Row 2")), verdict)
    }

    @Test
    fun `fails a value check on an element without a value`() {
        val verdict = evaluate(ElementCheck.HasValue("x", TextMatch.EXACT), rows, first)

        assertEquals(CheckVerdict.Failed(first), verdict)
    }

    @Test
    fun `matches a value by regex`() {
        val field = namedNode("Search").copy(value = "hello world")

        val verdict = evaluate(ElementCheck.HasValue("^hello", TextMatch.REGEX), byName("Search"), field)

        assertEquals(CheckVerdict.Passed(field), verdict)
    }

    @Test
    fun `fails a value check when the value differs`() {
        val field = namedNode("Search").copy(value = "hello world")

        val verdict = evaluate(ElementCheck.HasValue("hello", TextMatch.EXACT), byName("Search"), field)

        assertEquals(CheckVerdict.Failed(field), verdict)
    }

    @Test
    fun `answers ambiguous for a state check on two elements`() {
        val verdict = evaluate(ElementCheck.HasState(NodeState.ENABLED, isExpected = true), rows, first, second)

        assertEquals(CheckVerdict.Ambiguous(listOf(first, second)), verdict)
    }

    @Test
    fun `uses the index for a state check`() {
        val disabled = namedNode("Row 2").copy(states = setOf(NodeState.SHOWING))
        val target = TapTarget.ByText("Row", TextMatch.CONTAINS, index = 1)

        val verdict = evaluate(ElementCheck.HasState(NodeState.ENABLED, isExpected = false), target, first, disabled)

        assertEquals(CheckVerdict.Passed(disabled), verdict)
    }

    @Test
    fun `passes disabled when enabled is absent`() {
        val locked = namedNode("Locked").copy(states = setOf(NodeState.SHOWING))

        val verdict = evaluate(ElementCheck.HasState(NodeState.ENABLED, isExpected = false), byName("Locked"), locked)

        assertEquals(CheckVerdict.Passed(locked), verdict)
    }

    @Test
    fun `fails a state check when the state is present but not expected`() {
        val verdict = evaluate(ElementCheck.HasState(NodeState.ENABLED, isExpected = false), byName("Row 1"), first)

        assertEquals(CheckVerdict.Failed(first), verdict)
    }

    @Test
    fun `masks the node in a failed check`() {
        val password = namedNode("Password", role = PASSWORD_ROLE).copy(value = "hunter2")

        val verdict = evaluate(ElementCheck.HasValue("nope", TextMatch.EXACT), byName("Password"), password)

        assertEquals(CheckVerdict.Failed(password.copy(value = MASKED_VALUE)), verdict)
    }

    private fun byName(name: String) = TapTarget.ByText(name, TextMatch.EXACT, index = null)

    private fun evaluate(
        check: ElementCheck,
        target: TapTarget,
        vararg nodes: UiNode,
    ): CheckVerdict {
        val windows: List<WindowTree> = listOf(windowOf(*nodes))
        return evaluateCheck(windows, isComplete = true, CheckRequest(target, check))
    }
}
