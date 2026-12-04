package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WaitableMissTest {
    @Test
    fun `waits for a missing element`() {
        assertTrue(isWaitableMiss(AgentError.NotFound(listOf("Save"), MissingSubject.ELEMENT)))
    }

    @Test
    fun `waits for an element missing inside a file dialog`() {
        assertTrue(isWaitableMiss(AgentError.NotFound(emptyList(), reason = NotFoundReason.IN_FILE_DIALOG)))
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
        assertFalse(isWaitableMiss(AgentError.Timeout(PARTIAL_TREE_MESSAGE)))
    }

    @Test
    fun `does not wait after an internal error`() {
        assertFalse(isWaitableMiss(AgentError.Internal("boom")))
    }
}
