package com.mitsinsar.cdb.cli.screenshot.element

import com.mitsinsar.cdb.cli.AgentRefusal
import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.FlagNames
import com.mitsinsar.cdb.cli.FoundApp
import com.mitsinsar.cdb.cli.TypedOutcome
import com.mitsinsar.cdb.cli.agentFailure
import com.mitsinsar.cdb.cli.marks.AppMarks
import com.mitsinsar.cdb.cli.marks.MarkResolution
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.marks.markWindowConflict
import com.mitsinsar.cdb.cli.screenshot.ShotWindow
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.MarkedElement
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.request.markedElementOf
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.tree.UiNode

internal data class ElementShotRequest(
    val where: ShotWindow,
    val target: TargetDraft,
    val names: FlagNames,
)

internal sealed interface ElementCapture {
    data class Captured(
        val answer: AppAnswer<CommandResult.ScreenshotResult>,
        val element: MarkedElement,
    ) : ElementCapture

    data class Failed(
        val failure: CommandFailure,
    ) : ElementCapture
}

internal fun captureElement(
    request: ElementShotRequest,
    runner: CommandRunner,
    marks: MarkStore,
): ElementCapture =
    when (val target = request.target) {
        is TargetDraft.Given -> captureFound(request, target, runner)
        is TargetDraft.Numbered -> captureNumbered(request, target.number, NumberedRunner(runner, marks))
    }

private data class NumberedRunner(
    val runner: CommandRunner,
    val marks: MarkStore,
)

private fun captureFound(
    request: ElementShotRequest,
    target: TargetDraft.Given,
    runner: CommandRunner,
): ElementCapture {
    val find = Command.Find(target.target, request.where.window)
    val found =
        when (val matches = typedOutcomeOf<CommandResult.Matches>(runner.runIfSupported(request.where.app, find))) {
            is TypedOutcome.Failed -> return ElementCapture.Failed(matches.failure)
            is TypedOutcome.Answered -> matches.answer
        }
    val node =
        found.result.nodes.singleOrNull()
            ?: return ElementCapture.Failed(notOneMatch(found, find, request.names))
    val capture = Command.Screenshot(WindowSelector.ByIndex(node.windowIndex), withTree = true)
    val outcome = runner.runIfSupportedOn(found.app, capture, capturingNames(request))
    return capturedFrom(typedOutcomeOf(outcome), markedElementOf(node))
}

private fun notOneMatch(
    found: AppAnswer<CommandResult.Matches>,
    find: Command.Find,
    names: FlagNames,
): CommandFailure = agentFailure(AgentRefusal(found.app, noSingleMatch(found.result.nodes), find), find, names)

private fun noSingleMatch(nodes: List<UiNode>): AgentError {
    if (nodes.isEmpty()) return AgentError.NotFound(emptyList(), MissingSubject.ELEMENT)
    return AgentError.Ambiguous(nodes)
}

private fun captureNumbered(
    request: ElementShotRequest,
    number: Int,
    numbered: NumberedRunner,
): ElementCapture {
    val app =
        when (val found = numbered.runner.findApp(request.where.app)) {
            is FoundApp.Failed -> return ElementCapture.Failed(found.failure)
            is FoundApp.Found -> found.app
        }
    val mark =
        when (val resolution = AppMarks(app, { numbered.marks.load(app) }, request.names).resolveNumber(number)) {
            is MarkResolution.Refused -> return ElementCapture.Failed(resolution.failure)
            is MarkResolution.Found -> resolution.mark
        }
    markWindowConflict(mark, request.where.window, request.names.window)?.let { conflict ->
        return ElementCapture.Failed(conflict)
    }
    val capture = Command.Screenshot(WindowSelector.ByIndex(mark.element.windowIndex), withTree = true)
    val outcome = numbered.runner.runIfSupportedOn(app, capture, capturingNames(request))
    return capturedFrom(typedOutcomeOf(outcome), mark.element)
}

private fun capturingNames(request: ElementShotRequest): FlagNames =
    request.names.copy(screenshotTree = ElementShotText.NEEDS_A_TREE)

private fun capturedFrom(
    outcome: TypedOutcome<CommandResult.ScreenshotResult>,
    element: MarkedElement,
): ElementCapture =
    when (outcome) {
        is TypedOutcome.Failed -> ElementCapture.Failed(outcome.failure)
        is TypedOutcome.Answered -> ElementCapture.Captured(outcome.answer, element)
    }
