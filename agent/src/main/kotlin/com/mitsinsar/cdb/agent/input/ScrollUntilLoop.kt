package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ScrollDirection
import com.mitsinsar.cdb.protocol.response.Response.Outcome

private const val STEPS_PER_SCROLL = 1
private const val SMALLEST_STEP_SHARE = 0.25
private const val SHARE_KEPT_ON_TURNING = 0.5

internal data class ScrollRun(
    val request: Command.ScrollUntil,
    val pointer: PointerTarget,
    val client: ClientLink,
    val deadlineNanos: Long,
)

private data class ScrollHistory(
    val steps: Int = 0,
    val observations: List<ScrollObservation> = emptyList(),
    val seenTexts: Set<String> = emptySet(),
    val lastWheel: WheelScroll? = null,
) {
    fun seeing(sight: ScrollSight.Seen): ScrollHistory =
        copy(
            observations = (observations + sight.observation).takeLast(UNCHANGED_STEPS_AT_END),
            seenTexts = seenTexts + sight.candidateTexts,
        )

    fun after(wheel: WheelScroll): ScrollHistory = copy(steps = steps + 1, lastWheel = wheel)

    // A step that carries the element from one side of the pane to the other is larger than the room where it shows
    // whole. Each turn back halves the step, so the scrolling closes in on the element instead of bouncing past it.
    fun wheelToward(direction: ScrollDirection): WheelScroll {
        val previous = lastWheel ?: return WheelScroll(direction, STEPS_PER_SCROLL)
        if (previous.direction == direction) return previous
        val share = maxOf(previous.stepShare * SHARE_KEPT_ON_TURNING, SMALLEST_STEP_SHARE)
        return WheelScroll(direction, STEPS_PER_SCROLL, share)
    }
}

internal class ScrollUntilLoop(
    private val sightReader: ScrollSightReader,
    private val wheelSteps: WheelSteps,
    private val nanoTime: () -> Long,
) {
    fun scroll(run: ScrollRun): Outcome = scrollUntilShown(run, ScrollHistory())

    private tailrec fun scrollUntilShown(
        run: ScrollRun,
        history: ScrollHistory,
    ): Outcome =
        when (val step = takeStep(run, history)) {
            is ScrollStep.Answered -> step.outcome
            is ScrollStep.Continued -> scrollUntilShown(run, step.history)
        }

    private fun takeStep(
        run: ScrollRun,
        history: ScrollHistory,
    ): ScrollStep =
        when (val read = sightReader.read(run.request)) {
            is ScrollSight.Seen -> stepWith(read, run, history)
            is ScrollSight.Failed -> answered(Outcome.Failure(read.error))
        }

    private fun stepWith(
        sight: ScrollSight.Seen,
        run: ScrollRun,
        history: ScrollHistory,
    ): ScrollStep {
        val decision = decideScroll(sight.observation, history.observations, run.request.direction)
        if (decision == ScrollDecision.EndReached && sight.isComplete) return afterStop(sight, run, history)
        return stepAfter(decision, run, SeenHistory(history.seeing(sight), sight.isComplete))
    }

    // Positions in the tree change only when the app next lays out, which a slow machine can do well after a step's
    // wait. A column that only looks stopped is read again for a while before the end is reported.
    private fun afterStop(
        sight: ScrollSight.Seen,
        run: ScrollRun,
        history: ScrollHistory,
    ): ScrollStep {
        val stopped = StoppedSight(run, sight.observation)
        val seenHistory = history.seeing(sight)
        return when (val recheck = sightReader.readUntilMoved(stopped)) {
            Recheck.StillStopped -> answered(endOfScrollAnswer(missOf(run, seenHistory)))
            is Recheck.Moved -> stepWith(recheck.sight, run, seenHistory)
            is Recheck.Failed -> answered(Outcome.Failure(recheck.error))
        }
    }

    private fun stepAfter(
        decision: ScrollDecision,
        run: ScrollRun,
        seen: SeenHistory,
    ): ScrollStep {
        val history = seen.history
        return when {
            decision is ScrollDecision.Shown -> answered(scrolledToAnswer(decision.node, history.steps))
            !seen.isComplete -> answered(partialReadAnswer())
            hasRunOut(run, history) -> answered(runOutAnswer(missOf(run, history)))
            else -> scrollOnce(run, history, scrollDirectionAfter(decision, run.request.direction))
        }
    }

    private fun missOf(
        run: ScrollRun,
        history: ScrollHistory,
    ): ScrollMiss = ScrollMiss(run.request.target, history.seenTexts, history.steps)

    private fun hasRunOut(
        run: ScrollRun,
        history: ScrollHistory,
    ): Boolean = history.steps >= run.request.maxSteps || nanoTime() - run.deadlineNanos >= 0

    private fun scrollOnce(
        run: ScrollRun,
        history: ScrollHistory,
        direction: ScrollDirection,
    ): ScrollStep {
        val wheel = history.wheelToward(direction)
        return when (wheelSteps.scroll(run.pointer, wheel, run.client)) {
            is WheelResult.Scrolled -> ScrollStep.Continued(history.after(wheel))
            is WheelResult.ClientLeft -> answered(clientLeftAnswer(history.steps))
        }
    }

    private fun answered(outcome: Outcome): ScrollStep = ScrollStep.Answered(outcome)

    private data class SeenHistory(
        val history: ScrollHistory,
        val isComplete: Boolean,
    )

    private sealed interface ScrollStep {
        data class Answered(
            val outcome: Outcome,
        ) : ScrollStep

        data class Continued(
            val history: ScrollHistory,
        ) : ScrollStep
    }
}
