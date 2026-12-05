package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.tree.Bounds
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TargetWaitRuleTest {
    @Test
    fun `waits for a missing element`() {
        assertTrue(isWaitableMiss(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT)))
    }

    @Test
    fun `waits for an element missing inside a file dialog`() {
        assertTrue(isWaitableMiss(AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)))
    }

    @Test
    fun `does not wait for an element that is still scrolled out`() {
        assertFalse(isWaitableMiss(AgentError.NotFound(listOf("Save"), reason = NotFoundReason.STILL_SCROLLED_OUT)))
    }

    @Test
    fun `waits for a missing window`() {
        assertTrue(isWaitableMiss(AgentError.NotFound(listOf("Settings"), MissingSubject.WINDOW)))
    }

    @Test
    fun `does not wait for a missing route`() {
        assertFalse(isWaitableMiss(AgentError.NotFound(emptyList(), MissingSubject.ROUTE)))
    }

    @Test
    fun `does not wait when several elements match`() {
        assertFalse(isWaitableMiss(AgentError.Ambiguous(emptyList())))
    }

    @Test
    fun `does not wait for a bad request`() {
        assertFalse(isWaitableMiss(AgentError.BadRequest("Pointing at 1,2 needs one window")))
    }

    @Test
    fun `does not wait after a timeout`() {
        assertFalse(isWaitableMiss(AgentError.Timeout("The tree was read only in part")))
    }

    @Test
    fun `does not wait after an internal error`() {
        assertFalse(isWaitableMiss(AgentError.Internal("boom")))
    }

    @Test
    fun `waits for an element named by its text`() {
        assertTrue(canWaitFor(TapTarget.ByText("Save", TextMatch.EXACT, index = null)))
    }

    @Test
    fun `does not wait for a numbered element`() {
        val element = MarkedElement("push button", "Save", null, 0, Bounds(0.0, 0.0, 10.0, 10.0))

        assertFalse(canWaitFor(TapTarget.ByMark(1, element)))
    }
}
