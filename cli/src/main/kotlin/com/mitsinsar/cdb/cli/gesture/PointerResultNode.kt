package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun pointerResultNode(result: CommandResult): UiNode? =
    when (result) {
        is CommandResult.Tapped -> result.node
        is CommandResult.DoubleTapped -> result.node
        is CommandResult.RightClicked -> result.node
        is CommandResult.Hovered -> result.node
        is CommandResult.LongPressed -> result.node
        else -> null
    }

internal fun pointerScrolledSteps(result: CommandResult): Int =
    when (result) {
        is CommandResult.Tapped -> result.scrolledSteps
        is CommandResult.DoubleTapped -> result.scrolledSteps
        is CommandResult.RightClicked -> result.scrolledSteps
        is CommandResult.Hovered -> result.scrolledSteps
        is CommandResult.LongPressed -> result.scrolledSteps
        else -> 0
    }
