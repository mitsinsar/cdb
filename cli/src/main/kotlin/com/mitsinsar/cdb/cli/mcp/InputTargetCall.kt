package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.input.InputDraftChoice
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.input.chooseInputDraft
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal fun sendToInputTarget(
    input: InputTargetInput,
    names: InputTargetNames,
    send: (TargetDraft?) -> ToolAnswer,
): ToolAnswer =
    when (val choice = chooseInputDraft(input, names)) {
        is InputDraftChoice.Chosen -> send(choice.target)
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
