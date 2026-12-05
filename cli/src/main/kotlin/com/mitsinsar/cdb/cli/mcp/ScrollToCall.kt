package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.draftWith
import com.mitsinsar.cdb.cli.gesture.ScrollOptionValues
import com.mitsinsar.cdb.cli.gesture.ScrollToChoice
import com.mitsinsar.cdb.cli.gesture.ScrollToRequest
import com.mitsinsar.cdb.cli.gesture.TypedScrollFlag
import com.mitsinsar.cdb.cli.gesture.chooseScrollTo
import com.mitsinsar.cdb.cli.gesture.scrolledIntoViewText
import com.mitsinsar.cdb.cli.gesture.typedScrollFlags
import com.mitsinsar.cdb.cli.input.targetWaitOrDefault
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.ScrollRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal fun scrollToTarget(
    call: ScrollCall,
    target: TargetDraft,
): ToolAnswer {
    val request = ScrollToRequest(target, typedScrollParameters(call.request), call.request.maxSteps)
    return when (val choice = chooseScrollTo(request, SCROLL_PARAMETERS.to.text)) {
        is ScrollToChoice.Chosen -> sendScrollTo(call, choice)
        is ScrollToChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
    }
}

private fun sendScrollTo(
    call: ScrollCall,
    choice: ScrollToChoice.Chosen,
): ToolAnswer {
    val waitMs = targetWaitOrDefault(call.request.waitMs)
    val window = windowOf(call.request.window)
    val draft = draftWith(choice.target) { resolved -> Command.ScrollTo(resolved, window, choice.maxSteps, waitMs) }
    val outcome = call.runner.runIfSupported(call.request.app, draft)
    return typedOutcomeOf<CommandResult.ScrolledTo>(outcome).toAnswer { answer ->
        succeeded(scrolledIntoViewText(answer.result), CommandResultCodec.encodeObject(answer.result))
    }
}

private fun typedScrollParameters(request: ScrollRequest): List<TypedScrollFlag> {
    val values =
        ScrollOptionValues(
            direction = request.direction != null,
            untilText = request.until != null,
            untilTag = request.untilTag != null,
            isContains = request.contains,
            isRegex = request.regex,
            hasRole = request.role != null,
            hasSteps = request.steps != null,
            hasTimeout = request.timeoutMs != null,
        )
    return typedScrollFlags(values, givenContainerParameter(request), SCROLL_PARAMETERS)
}

internal fun givenContainerParameter(request: ScrollRequest): String? {
    val names = SCROLL_CONTAINER_PARAMETERS
    return listOfNotNull(
        names.selector.text.takeIf { request.inText != null },
        names.selector.contains.takeIf { request.inContains },
        names.selector.regex.takeIf { request.inRegex },
        names.selector.tag.takeIf { request.inTag != null },
        names.selector.role.takeIf { request.inRole != null },
        names.selector.index.takeIf { request.inIndex != null },
        names.mark.takeIf { request.inMark != null },
    ).firstOrNull()
}
