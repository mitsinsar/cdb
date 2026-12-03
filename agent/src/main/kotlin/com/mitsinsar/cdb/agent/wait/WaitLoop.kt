package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import com.mitsinsar.cdb.protocol.response.WaitOutcome

internal class WaitLoop(
    private val clock: WaitClock,
    private val sleeper: (Long) -> Unit,
) {
    fun run(
        request: WaitRequest,
        check: () -> WaitCheck,
        isCancelled: () -> Boolean,
    ): WaitResult {
        val deadlineNanos = deadlineAfter(clock.nowNanos(), request.timeoutNanos)
        return poll(WaitRun(request, deadlineNanos, WaitHooks(check, isCancelled)))
    }

    private tailrec fun poll(run: WaitRun): WaitResult {
        if (run.hooks.isCancelled()) return WaitResult.Cancelled
        return when (val step = stepOf(run.request, run.progress, run.hooks.check())) {
            is WaitStep.Done -> {
                WaitResult.Answered(step.outcome)
            }

            is WaitStep.Continue -> {
                val remainingNanos = run.deadlineNanos - clock.nowNanos()
                if (remainingNanos <= 0) {
                    WaitResult.Answered(timedOut(run.request, run.progress))
                } else {
                    sleeper(minOf(nextPollDelayNanos(run.request.pollNanos, step.edtNanos), remainingNanos))
                    poll(run)
                }
            }
        }
    }

    private fun stepOf(
        request: WaitRequest,
        progress: WaitProgress,
        check: WaitCheck,
    ): WaitStep =
        when (check) {
            is WaitCheck.Read -> stepOfRead(request, progress, check.snapshot)
            is WaitCheck.IdleRead -> stepOfIdle(request, progress, check)
            is WaitCheck.Unchanged -> WaitStep.Continue(check.edtNanos)
            WaitCheck.UiNotStarted -> WaitStep.Continue(0)
            WaitCheck.ComposeNotSeen -> composeNotSeen(progress)
            is WaitCheck.Failed -> WaitStep.Done(Outcome.Failure(check.error))
        }

    private fun stepOfRead(
        request: WaitRequest,
        progress: WaitProgress,
        snapshot: WaitSnapshot,
    ): WaitStep =
        when (val evaluation = evaluate(request.condition, snapshot, progress.baseline)) {
            is WaitEvaluation.Met -> WaitStep.Done(Outcome.Success(CommandResult.Waited(evaluation.outcome)))
            is WaitEvaluation.Error -> WaitStep.Done(Outcome.Failure(evaluation.error))
            is WaitEvaluation.NotYet -> notYet(progress, evaluation, snapshot)
            is WaitEvaluation.Watching -> watching(progress, evaluation, snapshot)
        }

    private fun notYet(
        progress: WaitProgress,
        evaluation: WaitEvaluation.NotYet,
        snapshot: WaitSnapshot,
    ): WaitStep {
        progress.closest = evaluation.closest
        return WaitStep.Continue(snapshot.edtNanos)
    }

    private fun watching(
        progress: WaitProgress,
        evaluation: WaitEvaluation.Watching,
        snapshot: WaitSnapshot,
    ): WaitStep {
        progress.baseline = evaluation.baseline
        return WaitStep.Continue(snapshot.edtNanos)
    }

    private fun stepOfIdle(
        request: WaitRequest,
        progress: WaitProgress,
        check: WaitCheck.IdleRead,
    ): WaitStep {
        progress.busy = BUSY_MESSAGE
        if (!check.isIdle) {
            progress.idleSinceNanos = null
            return WaitStep.Continue(check.edtNanos)
        }
        val now = clock.nowNanos()
        val idleSince = progress.idleSinceNanos ?: now
        progress.idleSinceNanos = idleSince
        if (now - idleSince < request.quietForNanos) return WaitStep.Continue(check.edtNanos)
        return WaitStep.Done(Outcome.Success(CommandResult.Waited(WaitOutcome.Idle)))
    }

    private fun composeNotSeen(progress: WaitProgress): WaitStep {
        progress.busy = NO_COMPOSE_MESSAGE
        progress.idleSinceNanos = null
        return WaitStep.Continue(0)
    }

    private fun timedOut(
        request: WaitRequest,
        progress: WaitProgress,
    ): Outcome {
        val error =
            AgentError.Timeout(
                timeoutMessageOf(request),
                progress.closest,
                busyOf(request.condition, progress.busy),
                isWaitExpired = true,
            )
        return Outcome.Failure(error)
    }
}

private fun deadlineAfter(
    startNanos: Long,
    timeoutNanos: Long,
): Long {
    if (startNanos > 0 && timeoutNanos > Long.MAX_VALUE - startNanos) return Long.MAX_VALUE
    return startNanos + timeoutNanos
}

private class WaitRun(
    val request: WaitRequest,
    val deadlineNanos: Long,
    val hooks: WaitHooks,
) {
    val progress = WaitProgress()
}

private class WaitHooks(
    val check: () -> WaitCheck,
    val isCancelled: () -> Boolean,
)
