package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.AgentErrorText
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.dump.sampleNode
import com.mitsinsar.cdb.protocol.request.COMMAND_DOUBLE_TAP
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class PointerGestureSupportTest {
    @TempDir
    lateinit var home: Path

    private val sliceOneInfo = CommandResult.InfoResult("0.1.0", windowCount = 1, SLICE_ONE_COMMANDS)

    @Test
    fun `exits three without double-tapping when the agent does not list double-tap`() {
        val harness =
            GestureCommandHarness(
                home,
                { runner -> PointerGestureCommand(runner, DOUBLE_TAP_KIND, NO_PROGRESS) },
                sliceOneInfo,
            )

        val run = harness.run(listOf("double-tap", "Settings")) { answered(CommandResult.DoubleTapped(sampleNode())) }

        assertEquals(ExitCode.NO_APP.value, run.result.statusCode)
        assertEquals(AgentErrorText.agentTooOld("Notes (pid 101)", COMMAND_DOUBLE_TAP) + "\n", run.result.stderr)
        assertEquals(emptyList<Command>(), run.sent)
    }
}
