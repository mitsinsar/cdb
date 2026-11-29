package dev.cdb.agent.wait

import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import dev.cdb.protocol.response.WaitOutcome

internal const val WAIT_CANCELLED_MESSAGE = "The wait was cancelled by the client"

internal class WaitLoop(
    private val clock: WaitClock,
    private val sleeper: (Long) -> Unit,
) {
    fun run(
        request: WaitRequest,
        check: () -> WaitCheck,
        isCancelled: () -> Boolean,
    ): Outcome {
        val deadlineNanos = clock.nowNanos() + request.timeoutNanos
        return poll(WaitRun(request, deadlineNanos, WaitHooks(check, isCancelled)))
    }

    private tailrec fun poll(run: WaitRun): Outcome {
        if (run.hooks.isCancelled()) return Outcome.Failure(AgentError.Internal(WAIT_CANCELLED_MESSAGE))
        return when (val step = stepOf(run.request, run.progress, run.hooks.check())) {
            is WaitStep.Done -> {
                step.outcome
            }

            is WaitStep.Continue -> {
                val remainingNanos = run.deadlineNanos - clock.nowNanos()
                if (remainingNanos <= 0) {
                    timedOut(run.request, run.progress)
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

    private fun timedOut(
        request: WaitRequest,
        progress: WaitProgress,
    ): Outcome {
        val error = AgentError.Timeout(timeoutMessageOf(request), progress.closest, busyOf(request.condition))
        return Outcome.Failure(error)
    }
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
