package dev.cdb.cli.mcp

import dev.cdb.cli.SELECTOR_FEATURES
import dev.cdb.cli.gesture.GESTURE_INFO
import dev.cdb.cli.gesture.answered
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_DRAG_VIA
import dev.cdb.protocol.request.FEATURE_SELECTOR_MARK
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.tree.UiNode
import java.nio.file.Path

internal val LATER_ROW =
    UiNode("text", "Row 40", null, emptySet(), null, Bounds(0.0, 100.0, 200.0, 20.0), null, 0, emptyList())
internal val GESTURE_SETTINGS =
    UiNode("button", "Settings", null, emptySet(), null, Bounds(0.0, 0.0, 80.0, 20.0), null, 0, emptyList())
internal val SEVERAL_MATCHES = AgentError.Ambiguous(listOf(GESTURE_SETTINGS, GESTURE_SETTINGS))

private val SELECTOR_GESTURE_INFO =
    GESTURE_INFO.copy(features = SELECTOR_FEATURES + FEATURE_SELECTOR_MARK + FEATURE_DRAG_VIA)

internal class GestureCallsHarness(
    private val home: Path,
) {
    private val received = mutableListOf<Command>()
    val marks = MemoryMarkStore()
    val notes = samplePortFile(pid = 101, name = "Notes")

    val sent: List<Command> get() = received.toList()

    fun toolsAnswering(result: CommandResult): CliCdbTools = toolsAnswering(answered(result))

    fun toolsAnswering(answer: ClientResult): CliCdbTools {
        writePortFile(home, notes)
        return cliToolsRemembering(home, marks) { command ->
            if (command == Command.Info) return@cliToolsRemembering answered(SELECTOR_GESTURE_INFO)
            received.add(command)
            answer
        }
    }
}

internal fun firstLineOf(answer: ToolAnswer): String = (answer as ToolAnswer.Failed).message.lines().first()

internal fun encoded(result: CommandResult) = CommandResultCodec.encodeObject(result)
