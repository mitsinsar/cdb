package dev.cdb.agent.input

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.Point
import java.awt.Window

internal sealed interface TapPlan {
    data class Click(
        val window: Window,
        val point: Point,
        val tapped: CommandResult.Tapped,
        val outsideWindowMessage: String,
    ) : TapPlan

    data class Refused(
        val error: AgentError,
    ) : TapPlan

    data object FocusBeingAnnounced : TapPlan
}
