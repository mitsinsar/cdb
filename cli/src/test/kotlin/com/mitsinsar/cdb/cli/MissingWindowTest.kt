package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MissingWindowTest {
    private val failure = CommandFailure(ExitCode.CHECK_FAILED, "No window")

    @Test
    fun `says a window is missing when the agent found no window`() {
        val outcome = refusedWith(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.WINDOW))

        assertTrue(isMissingWindow(outcome))
    }

    @Test
    fun `says no window is missing when the agent found no element`() {
        val outcome = refusedWith(AgentError.NotFound(closest = emptyList(), subject = MissingSubject.ELEMENT))

        assertFalse(isMissingWindow(outcome))
    }

    @Test
    fun `says no window is missing when the agent did not answer`() {
        assertFalse(isMissingWindow(RunOutcome.Failed(failure)))
    }

    private fun refusedWith(error: AgentError): RunOutcome.Failed =
        RunOutcome.Failed(failure, AgentRefusal(samplePortFile(pid = 1, name = "Notes"), error, Command.ListWindows))
}
