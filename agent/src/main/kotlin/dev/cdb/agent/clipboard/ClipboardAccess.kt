package dev.cdb.agent.clipboard

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal const val CLIPBOARD_TIMEOUT_MS = 2_000L
private const val CLIPBOARD_THREAD_NAME = "cdb-clipboard"

internal sealed interface ClipboardCall<out T> {
    data class Done<T>(
        val value: T,
    ) : ClipboardCall<T>

    data object TimedOut : ClipboardCall<Nothing>

    data class Failed(
        val error: Throwable,
    ) : ClipboardCall<Nothing>
}

internal class PendingCall<T>(
    private val outcome: CompletableFuture<ClipboardCall<T>>,
    private val timeoutMs: Long,
) {
    fun await(): ClipboardCall<T> =
        try {
            outcome.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (ignoredTimedOut: TimeoutException) {
            ClipboardCall.TimedOut
        }
}

internal class ClipboardAccess(
    private val clipboard: SystemClipboard,
    private val timeoutMs: Long,
) {
    val timeoutMessage: String = "The clipboard did not answer within $timeoutMs ms"

    fun <T> call(work: (SystemClipboard) -> T): ClipboardCall<T> = start(work).await()

    fun <T> start(work: (SystemClipboard) -> T): PendingCall<T> {
        val outcome = CompletableFuture<ClipboardCall<T>>()
        Thread({ outcome.complete(runCapturing(work)) }, CLIPBOARD_THREAD_NAME)
            .apply { isDaemon = true }
            .start()
        return PendingCall(outcome, timeoutMs)
    }

    private fun <T> runCapturing(work: (SystemClipboard) -> T): ClipboardCall<T> =
        runCatching { work(clipboard) }.fold(
            onSuccess = { value -> ClipboardCall.Done(value) },
            onFailure = { error -> ClipboardCall.Failed(error) },
        )
}
