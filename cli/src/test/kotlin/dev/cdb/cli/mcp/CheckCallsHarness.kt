package dev.cdb.cli.mcp

import dev.cdb.cli.SELECTOR_FEATURES
import dev.cdb.cli.dump.sampleNode
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.protocol.request.COMMAND_ASSERT
import dev.cdb.protocol.request.COMMAND_FIND
import dev.cdb.protocol.request.COMMAND_WAIT
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_ELEMENT_CHECKS
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response
import dev.cdb.protocol.tree.Bounds
import java.nio.file.Path

private val CHECK_COMMANDS = SLICE_ONE_COMMANDS + listOf(COMMAND_FIND, COMMAND_ASSERT, COMMAND_WAIT)
private val CHECK_FEATURES = SELECTOR_FEATURES + FEATURE_ELEMENT_CHECKS + FEATURE_SELECTOR_MARK

internal val VOLUME_NODE = sampleNode(name = "Volume").copy(value = "50")
internal val VOLUME_TARGET = TapTarget.ByText("Volume", TextMatch.EXACT, index = null)
internal val CHECK_WINDOW_BOUNDS = Bounds(0.0, 0.0, 900.0, 400.0)
internal val SOME_POINT = TapTarget.At(50.0, 40.0)

internal class CheckCallsHarness(
    private val home: Path,
) {
    private val received = mutableListOf<Command>()
    val marks = MemoryMarkStore()
    val notes = samplePortFile(pid = 101, name = "Notes")

    val sent: List<Command> get() = received.toList()

    fun tools(result: CommandResult): CliCdbTools = tools(Response.Outcome.Success(result))

    fun tools(error: AgentError): CliCdbTools = tools(Response.Outcome.Failure(error))

    private fun tools(outcome: Response.Outcome): CliCdbTools {
        writePortFile(home, notes)
        val info = CommandResult.InfoResult("0.4.0", windowCount = 1, CHECK_COMMANDS, features = CHECK_FEATURES)
        return cliToolsRemembering(home, marks) { command ->
            if (command ==
                Command.Info
            ) {
                return@cliToolsRemembering ClientResult.Answered(Response.Outcome.Success(info))
            }
            received.add(command)
            ClientResult.Answered(outcome)
        }
    }
}
