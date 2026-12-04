package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.protocol.request.COMMAND_DRAG
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import com.mitsinsar.cdb.protocol.tree.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val notes = samplePortFile(pid = 101, name = "Notes")
private val dragViaInfo =
    CommandResult.InfoResult(
        "0.1.0",
        windowCount = 1,
        commands = SLICE_ONE_COMMANDS + COMMAND_DRAG,
        features = listOf(FEATURE_DRAG_VIA),
    )
private val dragVia =
    Command.Drag(
        TapTarget.ByText("Card", TextMatch.EXACT, index = null),
        TapTarget.ByText("Done", TextMatch.EXACT, index = null),
        window = null,
        steps = 10,
        durationMs = 300,
        via = listOf(Point(10.0, 20.0)),
        targetWaitMs = 2_000,
    )
private val elementMiss = AgentError.NotFound(closest = listOf("Cards"), subject = MissingSubject.ELEMENT)

class CommandRunnerTargetWaitTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `notes an agent that cannot wait from the info it already read when a drag with via points misses`() {
        writePortFile(home, notes)
        val sent = mutableListOf<Command>()

        val outcome = runner { command -> missOrInfo(command).also { sent.add(command) } }.runIfSupported(null, dragVia)

        val message = (outcome as RunOutcome.Failed).failure.message
        assertTrue(message.endsWith("\n" + TargetWaitText.agentCannotWait("Notes (pid 101)")), message)
        assertEquals(1, sent.count { command -> command == Command.Info }, sent.toString())
    }

    private fun runner(send: (Command) -> ClientResult) =
        CommandRunner(
            RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
        ) { _, command, _ -> send(command) }

    private fun missOrInfo(command: Command): ClientResult {
        if (command == Command.Info) return ClientResult.Answered(Response.Outcome.Success(dragViaInfo))
        return ClientResult.Answered(Response.Outcome.Failure(elementMiss))
    }
}
