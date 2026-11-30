package dev.cdb.cli.mcp

import dev.cdb.cli.input.InputTargetChoice
import dev.cdb.cli.input.chooseInputTarget
import dev.cdb.cli.selector.ElementSelector
import dev.cdb.cli.selector.SelectorNames
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.TapTarget

internal fun sendToInputTarget(
    selector: ElementSelector,
    names: SelectorNames,
    send: (TapTarget?) -> ToolAnswer,
): ToolAnswer =
    when (val choice = chooseInputTarget(selector, names)) {
        is InputTargetChoice.Chosen -> send(choice.target)
        is InputTargetChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
