package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.UiNode

private const val STEPS_PER_WHEEL = 1

internal data class ScrollIntoViewRequest(
    val target: TapTarget,
    val window: WindowSelector?,
    val maxSteps: Int,
    val client: ClientLink,
    val pick: MatchPick = MatchPick.ByIndex,
)

internal sealed interface IntoViewResult {
    data class InView(
        val node: UiNode,
        val steps: Int,
        val pick: MatchPick,
    ) : IntoViewResult

    data class StillScrolledOut(
        val steps: Int,
    ) : IntoViewResult

    data class Stopped(
        val error: AgentError,
    ) : IntoViewResult
}

internal fun stillScrolledOutError(steps: Int): AgentError.NotFound =
    AgentError.NotFound(emptyList(), MissingSubject.ELEMENT, NotFoundReason.STILL_SCROLLED_OUT, steps)

internal fun clientLeftScrollingError(steps: Int): AgentError.Timeout =
    AgentError.Timeout("The client disconnected after ${countSteps(steps)} of scrolling an element into view")

internal fun hasClientLeftAfterScrolling(
    inView: IntoViewResult.InView,
    client: ClientLink,
): Boolean = inView.steps > 0 && client.hasDisconnected()

internal class ScrollIntoView(
    private val edtTreeReader: EdtTreeReader,
    private val paneAim: PaneAim,
    private val wheelSteps: WheelSteps,
) {
    fun look(request: ScrollIntoViewRequest): IntoViewSight =
        when (val outcome = edtTreeReader.read(request.window)) {
            is EdtOutcome.Done -> intoViewSightOf(outcome.value, request)
            EdtOutcome.TimedOut -> IntoViewSight.Lost(AgentError.Timeout(edtTreeReader.timeoutMessage))
            is EdtOutcome.Failed -> IntoViewSight.Lost(agentErrorOf(outcome.error))
        }

    fun scroll(request: ScrollIntoViewRequest): IntoViewResult = scrollFrom(request, look(request))

    fun scrollFrom(
        request: ScrollIntoViewRequest,
        sight: IntoViewSight,
    ): IntoViewResult = scrollOn(request, SeenStep(sight, StepsTaken(previous = null, steps = 0)))

    private tailrec fun scrollOn(
        request: ScrollIntoViewRequest,
        seen: SeenStep,
    ): IntoViewResult =
        when (val step = stepFrom(seen, request)) {
            is IntoViewStep.Answered -> {
                step.result
            }

            is IntoViewStep.Continued -> {
                val held = request.copy(pick = step.pick)
                scrollOn(held, SeenStep(look(held), step.taken))
            }
        }

    private fun stepFrom(
        seen: SeenStep,
        request: ScrollIntoViewRequest,
    ): IntoViewStep {
        val taken = seen.taken
        return when (val sight = seen.sight) {
            is IntoViewSight.InView -> answered(IntoViewResult.InView(sight.node, taken.steps, sight.pick))
            IntoViewSight.Stuck -> answered(IntoViewResult.StillScrolledOut(taken.steps))
            is IntoViewSight.Lost -> answered(IntoViewResult.Stopped(sight.error))
            is IntoViewSight.OutOfView -> stepToward(sight, taken, request)
        }
    }

    private fun stepToward(
        sight: IntoViewSight.OutOfView,
        taken: StepsTaken,
        request: ScrollIntoViewRequest,
    ): IntoViewStep {
        val movement = NodeMovement(taken.previous, sight.node.bounds)
        if (!shouldKeepScrolling(movement, taken.steps, request.maxSteps)) {
            return answered(IntoViewResult.StillScrolledOut(taken.steps))
        }
        return when (val aim = paneAim.aim(sight.panePoint)) {
            is EdtOutcome.Done -> turnWheel(aim.value, sight, WheelTurn(taken, request.client))
            EdtOutcome.TimedOut -> answered(IntoViewResult.Stopped(AgentError.Timeout(edtTreeReader.timeoutMessage)))
            is EdtOutcome.Failed -> answered(IntoViewResult.Stopped(agentErrorOf(aim.error)))
        }
    }

    private fun turnWheel(
        pointer: PointerTarget?,
        sight: IntoViewSight.OutOfView,
        turn: WheelTurn,
    ): IntoViewStep {
        val steps = turn.taken.steps
        if (pointer == null) return answered(IntoViewResult.StillScrolledOut(steps))
        return when (wheelSteps.scroll(pointer, WheelScroll(sight.direction, STEPS_PER_WHEEL), turn.client)) {
            is WheelResult.Scrolled -> {
                IntoViewStep.Continued(StepsTaken(sight.node.bounds, steps + STEPS_PER_WHEEL), sight.pick)
            }

            is WheelResult.ClientLeft -> {
                answered(IntoViewResult.Stopped(clientLeftScrollingError(steps)))
            }
        }
    }

    private fun answered(result: IntoViewResult): IntoViewStep = IntoViewStep.Answered(result)

    private data class StepsTaken(
        val previous: Bounds?,
        val steps: Int,
    )

    private data class SeenStep(
        val sight: IntoViewSight,
        val taken: StepsTaken,
    )

    private data class WheelTurn(
        val taken: StepsTaken,
        val client: ClientLink,
    )

    private sealed interface IntoViewStep {
        data class Answered(
            val result: IntoViewResult,
        ) : IntoViewStep

        data class Continued(
            val taken: StepsTaken,
            val pick: MatchPick,
        ) : IntoViewStep
    }
}
