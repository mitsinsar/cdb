package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.tree.Point
import com.mitsinsar.cdb.protocol.tree.UiNode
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
        val errorAfterWait: AgentError = error,
    ) : PointerPlan

    data class ScrolledOut(
        val miss: Refused,
    ) : PointerPlan

    data object FocusBeingAnnounced : PointerPlan
}
