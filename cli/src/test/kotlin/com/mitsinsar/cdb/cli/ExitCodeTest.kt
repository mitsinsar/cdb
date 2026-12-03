package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.FailedHook
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExitCodeTest {
    @Test
    fun `maps every agent error to its exit code`() {
        assertEquals(ExitCode.NO_APP, exitCodeFor(AgentError.Unauthorized))
        assertEquals(ExitCode.NO_APP, exitCodeFor(AgentError.UnsupportedVersion(supported = 1)))
        assertEquals(ExitCode.BAD_USAGE, exitCodeFor(AgentError.BadRequest("missing field")))
        assertEquals(ExitCode.CHECK_FAILED, exitCodeFor(AgentError.NotFound(closest = emptyList())))
        assertEquals(ExitCode.CHECK_FAILED, exitCodeFor(AgentError.Ambiguous(matches = emptyList())))
        assertEquals(ExitCode.CHECK_FAILED, exitCodeFor(AgentError.Timeout("no window")))
        assertEquals(ExitCode.AGENT_ERROR, exitCodeFor(AgentError.Internal("boom")))
        assertEquals(ExitCode.NO_APP, exitCodeFor(AgentError.Busy))
    }

    @Test
    fun `gives each exit code its documented number`() {
        assertEquals(listOf(0, 1, 2, 3, 4), ExitCode.entries.map { code -> code.value })
    }

    @Test
    fun `exits one when a hook failed`() {
        val error = AgentError.HookFailed(FailedHook.Route("settings"), "java.lang.IllegalStateException: no")

        assertEquals(ExitCode.CHECK_FAILED, exitCodeFor(error))
    }
}
