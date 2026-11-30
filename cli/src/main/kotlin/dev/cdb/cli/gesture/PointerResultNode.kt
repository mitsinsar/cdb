package dev.cdb.cli.gesture

import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.tree.UiNode

internal fun pointerResultNode(result: CommandResult): UiNode? =
    when (result) {
        is CommandResult.Tapped -> result.node
        is CommandResult.DoubleTapped -> result.node
        is CommandResult.RightClicked -> result.node
        is CommandResult.Hovered -> result.node
        is CommandResult.LongPressed -> result.node
        else -> null
    }
