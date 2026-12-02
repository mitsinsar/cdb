package dev.cdb.cli.screenshot.element

import dev.cdb.cli.AgentRefusal
import dev.cdb.cli.AppAnswer
import dev.cdb.cli.CommandDraft
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.DraftOutcome
import dev.cdb.cli.FlagNames
import dev.cdb.cli.TypedOutcome
import dev.cdb.cli.agentFailure
import dev.cdb.cli.marks.AppMarks
import dev.cdb.cli.marks.MarkResolution
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.marks.markWindowConflict
import dev.cdb.cli.screenshot.ShotWindow
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.MarkedElement
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.request.markedElementOf
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.tree.UiNode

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
    return capturedFrom(typedOutcomeOf(runner.runIfSupportedOn(found.app, capture)), markedElementOf(node))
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

private data class NumberedRunner(
    val runner: CommandRunner,
    val marks: MarkStore,
)

private fun captureNumbered(
    request: ElementShotRequest,
    number: Int,
    numbered: NumberedRunner,
): ElementCapture {
    val draft = CommandDraft { appMarks -> numberedCapture(appMarks.resolveNumber(number), request) }
    val run = numbered.runner.run(request.where.app, draft)
    val captured =
        when (val outcome = typedOutcomeOf<CommandResult.ScreenshotResult>(run)) {
            is TypedOutcome.Failed -> return ElementCapture.Failed(outcome.failure)
            is TypedOutcome.Answered -> outcome.answer
        }
    val appMarks = AppMarks(captured.app, { numbered.marks.load(captured.app) }, request.names)
    return when (val resolution = appMarks.resolveNumber(number)) {
        is MarkResolution.Found -> ElementCapture.Captured(captured, resolution.mark.element)
        is MarkResolution.Refused -> ElementCapture.Failed(resolution.failure)
    }
}

private fun numberedCapture(
    resolution: MarkResolution,
    request: ElementShotRequest,
): DraftOutcome {
    val mark =
        when (resolution) {
            is MarkResolution.Refused -> return DraftOutcome.Refused(resolution.failure)
            is MarkResolution.Found -> resolution.mark
        }
    markWindowConflict(mark, request.where.window, request.names.window)?.let { conflict ->
        return DraftOutcome.Refused(conflict)
    }
    return DraftOutcome.Ready(Command.Screenshot(WindowSelector.ByIndex(mark.element.windowIndex), withTree = true))
}

private fun capturedFrom(
    outcome: TypedOutcome<CommandResult.ScreenshotResult>,
    element: MarkedElement,
): ElementCapture =
    when (outcome) {
        is TypedOutcome.Failed -> ElementCapture.Failed(outcome.failure)
        is TypedOutcome.Answered -> ElementCapture.Captured(outcome.answer, element)
    }
