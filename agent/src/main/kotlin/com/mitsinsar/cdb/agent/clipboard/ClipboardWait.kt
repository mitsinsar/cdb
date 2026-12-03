package com.mitsinsar.cdb.agent.clipboard

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

internal interface ClipboardWait {
    val timeoutMs: Long

    fun <T> await(outcome: CompletableFuture<ClipboardCall<T>>): ClipboardCall<T>
}

internal class TimedClipboardWait(
    override val timeoutMs: Long,
) : ClipboardWait {
    override fun <T> await(outcome: CompletableFuture<ClipboardCall<T>>): ClipboardCall<T> =
        try {
            outcome.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (ignoredTimedOut: TimeoutException) {
            ClipboardCall.TimedOut
        }
}
