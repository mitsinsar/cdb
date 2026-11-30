package dev.cdb.agent.clipboard

import java.util.concurrent.CompletableFuture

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
    private val wait: ClipboardWait,
) {
    var timedOutMs: Long = 0L
        private set

    fun await(): ClipboardCall<T> {
        val call = wait.await(outcome)
        if (call == ClipboardCall.TimedOut) timedOutMs += wait.timeoutMs
        return call
    }
}

internal class ClipboardAccess(
    private val clipboard: SystemClipboard,
    private val wait: ClipboardWait,
) {
    val timeoutMs: Long = wait.timeoutMs
    val timeoutMessage: String = "The clipboard did not answer within $timeoutMs ms"

    fun <T> call(work: (SystemClipboard) -> T): ClipboardCall<T> = start(work).await()

    fun <T> start(work: (SystemClipboard) -> T): PendingCall<T> {
        val outcome = CompletableFuture<ClipboardCall<T>>()
        Thread({ outcome.complete(runCapturing(work)) }, CLIPBOARD_THREAD_NAME)
            .apply { isDaemon = true }
            .start()
        return PendingCall(outcome, wait)
    }

    private fun <T> runCapturing(work: (SystemClipboard) -> T): ClipboardCall<T> =
        runCatching { work(clipboard) }.fold(
            onSuccess = { value -> ClipboardCall.Done(value) },
            onFailure = { error -> ClipboardCall.Failed(error) },
        )
}
