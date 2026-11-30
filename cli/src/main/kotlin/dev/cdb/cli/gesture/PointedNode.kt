package dev.cdb.cli.gesture

import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode

internal data class PointedNode(
    val node: UiNode?,
)

internal fun pointedNodeOf(result: CommandResult): PointedNode? =
    when (result) {
        is CommandResult.Tapped -> PointedNode(result.node)
        is CommandResult.DoubleTapped -> PointedNode(result.node)
        is CommandResult.RightClicked -> PointedNode(result.node)
        is CommandResult.Hovered -> PointedNode(result.node)
        else -> null
    }
