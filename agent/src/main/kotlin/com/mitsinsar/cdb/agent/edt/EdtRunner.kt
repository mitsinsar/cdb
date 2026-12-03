package com.mitsinsar.cdb.agent.edt

import java.awt.EventQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal const val EDT_TIMEOUT_MS = 5_000L

internal class EdtRunner(
    val timeoutMs: Long,
    private val nanoTime: () -> Long,
) {
    val timeoutMessage: String = "The app's UI thread did not answer within $timeoutMs ms"

    fun <T> run(block: (EdtRun) -> T): EdtOutcome<T> {
        val run = EdtRun(nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs))
        val outcome = CompletableFuture<EdtOutcome<T>>()
        EventQueue.invokeLater { runUnlessAbandoned(run, outcome, block) }
        return awaitOutcome(run, outcome)
    }

    private fun <T> runUnlessAbandoned(
        run: EdtRun,
        outcome: CompletableFuture<EdtOutcome<T>>,
        block: (EdtRun) -> T,
    ) {
        if (run.isAbandoned) return
        outcome.complete(runCapturing { block(run) })
    }

    private fun <T> awaitOutcome(
        run: EdtRun,
        outcome: CompletableFuture<EdtOutcome<T>>,
    ): EdtOutcome<T> =
        try {
            outcome.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (ignoredTimedOut: TimeoutException) {
            outcomeAfterTimeout(run, outcome)
        }

    // A committed block is already posting input; abandoning it could leave a mouse button pressed in the app.
    private fun <T> outcomeAfterTimeout(
        run: EdtRun,
        outcome: CompletableFuture<EdtOutcome<T>>,
    ): EdtOutcome<T> {
        if (run.tryAbandon()) return EdtOutcome.TimedOut
        return outcome.get()
    }

    private fun <T> runCapturing(block: () -> T): EdtOutcome<T> =
        runCatching(block).fold(
            onSuccess = { value -> EdtOutcome.Done(value) },
            onFailure = { error -> EdtOutcome.Failed(error) },
        )
}

internal sealed interface EdtOutcome<out T> {
    data class Done<T>(
        val value: T,
    ) : EdtOutcome<T>

    data object TimedOut : EdtOutcome<Nothing>

    data class Failed(
        val error: Throwable,
    ) : EdtOutcome<Nothing>
}
