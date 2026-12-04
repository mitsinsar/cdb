package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.input.InputDraftChoice
import com.mitsinsar.cdb.cli.input.InputTargetInput
import com.mitsinsar.cdb.cli.input.InputTargetNames
import com.mitsinsar.cdb.cli.input.TargetWaitChoice
import com.mitsinsar.cdb.cli.input.TargetWaitNames
import com.mitsinsar.cdb.cli.input.chooseInputDraft
import com.mitsinsar.cdb.cli.input.chooseTargetWait
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal data class RequestedWait(
    val names: TargetWaitNames,
    val requestedMs: Long?,
)

internal data class WaitedTarget(
    val draft: TargetDraft?,
    val waitMs: Long,
)

internal fun sendToInputTarget(
    input: InputTargetInput,
    names: InputTargetNames,
    send: (TargetDraft?) -> ToolAnswer,
): ToolAnswer =
    when (val choice = chooseInputDraft(input, names)) {
        is InputDraftChoice.Chosen -> send(choice.target)
        is InputDraftChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }

internal fun sendToWaitedTarget(
    input: InputTargetInput,
    requested: RequestedWait,
    send: (WaitedTarget) -> ToolAnswer,
): ToolAnswer =
    sendToInputTarget(input, requested.names.targets) { draft -> sendWithTargetWait(requested, draft, send) }

internal fun sendWithTargetWait(
    requested: RequestedWait,
    draft: TargetDraft?,
    send: (WaitedTarget) -> ToolAnswer,
): ToolAnswer =
    when (val wait = chooseTargetWait(requested.requestedMs, draft, requested.names)) {
        is TargetWaitChoice.Chosen -> send(WaitedTarget(draft, wait.waitMs))
        is TargetWaitChoice.Invalid -> ToolAnswer.InvalidArguments(wait.problem)
    }
