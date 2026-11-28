package dev.cdb.agent.edt

import java.awt.EventQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

internal const val EDT_TIMEOUT_MS = 5_000L

internal class EdtRunner(
    private val timeoutMs: Long,
) {
    val timeoutMessage: String = "The app's UI thread did not answer within $timeoutMs ms"

    fun <T> run(block: () -> T): EdtOutcome<T> {
        val outcome = CompletableFuture<EdtOutcome<T>>()
        EventQueue.invokeLater { outcome.complete(runCapturing(block)) }
        return outcome.completeOnTimeout(EdtOutcome.TimedOut, timeoutMs, TimeUnit.MILLISECONDS).join()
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
