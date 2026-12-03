package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.tree.patternTooExpensiveMessage
import com.mitsinsar.cdb.protocol.request.PatternTooExpensiveException
import com.mitsinsar.cdb.protocol.response.AgentError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CaughtErrorTest {
    @Test
    fun `answers bad_request naming the pattern when a regex is too expensive`() {
        val error = agentErrorOf(PatternTooExpensiveException("(.*a){8}b"))

        assertEquals(AgentError.BadRequest(patternTooExpensiveMessage("(.*a){8}b")), error)
    }

    @Test
    fun `answers internal for any other error`() {
        val error = agentErrorOf(IllegalStateException("boom"))

        assertEquals(AgentError.Internal("java.lang.IllegalStateException: boom"), error)
    }
}
