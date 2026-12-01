package dev.cdb.cli.mcp

import dev.cdb.cli.input.InputDraftChoice
import dev.cdb.cli.input.InputTargetInput
import dev.cdb.cli.input.InputTargetNames
import dev.cdb.cli.input.chooseInputDraft
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal fun sendToInputTarget(
    input: InputTargetInput,
    names: InputTargetNames,
    send: (TargetDraft?) -> ToolAnswer,
): ToolAnswer =
    when (val choice = chooseInputDraft(input, names)) {
        is InputDraftChoice.Chosen -> send(choice.target)
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
