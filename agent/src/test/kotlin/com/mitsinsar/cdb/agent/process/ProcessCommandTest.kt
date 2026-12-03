package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail

class ProcessCommandTest {
    private val connectedClient = ClientLink { false }

    @Test
    fun `answers the report from the reader`() {
        val command = ProcessCommand(lazy { testProcessReader() }) { true }

        val outcome = command.handle(Command.ProcessInfo(), connectedClient)

        val report = reportOf(outcome)
        assertEquals(FAKE_PROCESSORS, report.runtime.processors)
        assertEquals(FAKE_CPU_NS / NANOS_PER_MILLI, report.cpu.totalMs)
    }

    @Test
    fun `passes withThreads to the reader`() {
        val command = ProcessCommand(lazy { testProcessReader() }) { true }

        val withThreads = reportOf(command.handle(Command.ProcessInfo(withThreads = true), connectedClient))
        val withoutThreads = reportOf(command.handle(Command.ProcessInfo(withThreads = false), connectedClient))

        assertNotNull(withThreads.threadDump)
        assertNull(withoutThreads.threadDump)
    }

    @Test
    fun `answers an internal error naming java management when the module is missing`() {
        val command = ProcessCommand(lazy { testProcessReader() }) { false }

        val outcome = command.handle(Command.ProcessInfo(), connectedClient)

        assertEquals(Outcome.Failure(AgentError.Internal(ProcessText.NO_MANAGEMENT)), outcome)
        assertTrue(ProcessText.NO_MANAGEMENT.contains("java.management"))
    }

    @Test
    fun `never builds the reader when the module is missing`() {
        val command = ProcessCommand(lazy { fail("The reader was built") }) { false }

        command.handle(Command.ProcessInfo(withThreads = true), connectedClient)
    }

    private fun reportOf(outcome: Outcome): CommandResult.ProcessReport {
        check(outcome is Outcome.Success) { "The command failed: $outcome" }
        return outcome.result as CommandResult.ProcessReport
    }

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
