package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.SELECTOR_FEATURES
import com.mitsinsar.cdb.cli.gesture.GESTURE_INFO
import com.mitsinsar.cdb.cli.gesture.answered
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_SELECTOR_MARK
import com.mitsinsar.cdb.protocol.request.FEATURE_TARGET_WAIT
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode
import java.nio.file.Path

internal val LATER_ROW =
    UiNode("text", "Row 40", null, emptySet(), null, Bounds(0.0, 100.0, 200.0, 20.0), null, 0, emptyList())
internal val GESTURE_SETTINGS =
    UiNode("button", "Settings", null, emptySet(), null, Bounds(0.0, 0.0, 80.0, 20.0), null, 0, emptyList())
internal val SEVERAL_MATCHES = AgentError.Ambiguous(listOf(GESTURE_SETTINGS, GESTURE_SETTINGS))

private val SELECTOR_GESTURE_INFO =
    GESTURE_INFO.copy(
        features = SELECTOR_FEATURES + FEATURE_SELECTOR_MARK + FEATURE_DRAG_VIA + FEATURE_TARGET_WAIT,
    )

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
