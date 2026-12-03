package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.agentErrorOf
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.tree.EdtTreeReader
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome

private const val STEPS_PER_SCROLL = 1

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
) {
    fun seeing(sight: ScrollSight.Seen): ScrollHistory =
        copy(
            observations = (observations + sight.observation).takeLast(UNCHANGED_STEPS_AT_END),
            seenTexts = seenTexts + sight.candidateTexts,
        )

    fun afterStep(): ScrollHistory = copy(steps = steps + 1)
}

internal class ScrollUntilLoop(
    private val edtTreeReader: EdtTreeReader,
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
    ): ScrollStep {
        val sight =
            when (val read = readSight(run.request)) {
                is ScrollSight.Seen -> read
                is ScrollSight.Failed -> return answered(Outcome.Failure(read.error))
            }
        val decision = decideScroll(sight.observation, history.observations)
        return stepAfter(decision, run, SeenHistory(history.seeing(sight), sight.isComplete))
    }

    private fun readSight(request: Command.ScrollUntil): ScrollSight =
        when (val outcome = edtTreeReader.read(request.window)) {
            is EdtOutcome.Done -> sightOf(outcome.value, request)
            EdtOutcome.TimedOut -> ScrollSight.Failed(AgentError.Timeout(edtTreeReader.timeoutMessage))
            is EdtOutcome.Failed -> ScrollSight.Failed(agentErrorOf(outcome.error))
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
            decision == ScrollDecision.EndReached -> answered(endOfScrollAnswer(missOf(run, history)))
            hasRunOut(run, history) -> answered(runOutAnswer(missOf(run, history)))
            else -> scrollOnce(run, history)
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
    ): ScrollStep {
        val wheel = WheelScroll(run.request.direction, STEPS_PER_SCROLL)
        return when (wheelSteps.scroll(run.pointer, wheel, run.client)) {
            is WheelResult.Scrolled -> ScrollStep.Continued(history.afterStep())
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
