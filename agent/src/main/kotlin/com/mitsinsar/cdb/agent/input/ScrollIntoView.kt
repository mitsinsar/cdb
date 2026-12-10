package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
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
    private val sightReader: IntoViewSightReader,
    private val paneAim: PaneAim,
    private val wheelSteps: WheelSteps,
) {
    fun look(request: ScrollIntoViewRequest): IntoViewSight = sightReader.look(request)

    fun scroll(request: ScrollIntoViewRequest): IntoViewResult = scrollFrom(request, look(request))

    fun scrollFrom(
        request: ScrollIntoViewRequest,
        sight: IntoViewSight,
    ): IntoViewResult = scrollOn(request, SeenStep(sight, StepsTaken(previous = null, steps = 0, intoViewRecheckNanos)))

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

            is IntoViewStep.Reread -> {
                scrollOn(request.copy(pick = step.pick), step.seen)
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
        if (taken.steps >= request.maxSteps) return answered(IntoViewResult.StillScrolledOut(taken.steps))
        val movement = NodeMovement(taken.previous, sight.node.bounds)
        if (hasStayedPut(movement)) return recheckStayedPut(sight, taken, request)
        return when (val aim = paneAim.aim(sight.panePoint)) {
            is EdtOutcome.Done -> turnWheel(aim.value, sight, WheelTurn(taken, request.client))
            EdtOutcome.TimedOut -> answered(IntoViewResult.Stopped(AgentError.Timeout(sightReader.timeoutMessage)))
            is EdtOutcome.Failed -> answered(IntoViewResult.Stopped(agentErrorOf(aim.error)))
        }
    }

    // Positions in the tree change only when the app next lays out, which a slow machine can do well after a step's
    // wait. An element that only looks stuck is read again for a while, within one budget per scroll, before giving up.
    private fun recheckStayedPut(
        sight: IntoViewSight.OutOfView,
        taken: StepsTaken,
        request: ScrollIntoViewRequest,
    ): IntoViewStep {
        val stayedPut = StayedPut(request.copy(pick = sight.pick), sight.node.bounds, taken.recheckNanosLeft)
        return when (val rechecked = sightReader.lookWhileStill(stayedPut)) {
            RecheckedSight.StillPut -> {
                answered(IntoViewResult.StillScrolledOut(taken.steps))
            }

            is RecheckedSight.Changed -> {
                val left = taken.copy(recheckNanosLeft = rechecked.recheckNanosLeft)
                IntoViewStep.Reread(SeenStep(rechecked.sight, left), sight.pick)
            }
        }
    }

    private fun turnWheel(
        pointer: PointerTarget?,
        sight: IntoViewSight.OutOfView,
        turn: WheelTurn,
    ): IntoViewStep {
        val steps = turn.taken.steps
        if (pointer == null) return answered(IntoViewResult.StillScrolledOut(steps))
        val pane = ScrolledPane(pointer, sight.panePoint.viewport)
        return when (wheelSteps.scroll(pane, WheelScroll(sight.direction, STEPS_PER_WHEEL), turn.client)) {
            is WheelResult.Scrolled -> {
                IntoViewStep.Continued(
                    turn.taken.copy(previous = sight.node.bounds, steps = steps + STEPS_PER_WHEEL),
                    sight.pick,
                )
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
        val recheckNanosLeft: Long,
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

        data class Reread(
            val seen: SeenStep,
            val pick: MatchPick,
        ) : IntoViewStep
    }
}
