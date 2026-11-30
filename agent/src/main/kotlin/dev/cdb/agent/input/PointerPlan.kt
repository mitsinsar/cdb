package dev.cdb.agent.input

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.tree.Point
import dev.cdb.protocol.tree.UiNode
import java.awt.Window

internal sealed interface PointerPlan {
    data class Aimed(
        val window: Window,
        val point: Point,
        val node: UiNode?,
        val outsideWindowMessage: String,
    ) : PointerPlan

    data class Refused(
        val error: AgentError,
    ) : PointerPlan

    data object FocusBeingAnnounced : PointerPlan
}
