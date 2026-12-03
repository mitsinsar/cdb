package com.mitsinsar.cdb.agent.clipboard

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val SAFETY_TIMEOUT_MS = 5_000L

private fun textOf(contents: Transferable): String? = contents.getTransferData(DataFlavor.stringFlavor) as? String

internal class GatedWriteClipboard(
    @Volatile private var held: Transferable?,
    private val gatedText: String,
) : SystemClipboard {
    val writeStarted = CompletableFuture<Unit>()
    private val writeGate = CountDownLatch(1)
    private val writeFinished = CountDownLatch(1)

    @Volatile
    var restoreCount = 0

    override fun contents(): Transferable? = held

    override fun replace(contents: Transferable) {
        if (textOf(contents) != gatedText) {
            restoreCount += 1
            held = contents
            return
        }
        writeStarted.complete(Unit)
        writeGate.await()
        held = contents
        writeFinished.countDown()
    }

    fun isWriteHeldBack(): Boolean = writeGate.count > 0

    fun releaseWrite() {
        writeGate.countDown()
    }

    fun releaseWriteAndAwaitIt() {
        releaseWrite()
        writeFinished.await(SAFETY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }

    fun heldText(): String? = held?.let(::textOf)
}

// Stands in for the clipboard timeout without real time. The first call still running once the gated write has
// started is taken to be the write, and answers timed out at once. Waiting on that write again calls
// onWriteWaitedAgain, which may release it. Every other call is waited for.
internal class GatedWriteWait(
    private val clipboard: GatedWriteClipboard,
    private val onWriteWaitedAgain: () -> Unit,
) : ClipboardWait {
    override val timeoutMs: Long = SAFETY_TIMEOUT_MS

    @Volatile
    private var gatedWrite: CompletableFuture<*>? = null

    @Volatile
    private var hasTimedOutOnce = false

    override fun <T> await(outcome: CompletableFuture<ClipboardCall<T>>): ClipboardCall<T> {
        CompletableFuture.anyOf(outcome, clipboard.writeStarted).get(SAFETY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        if (outcome.isDone) return outcome.get()
        if (gatedWrite == null) gatedWrite = outcome
        if (gatedWrite !== outcome) return outcome.get(SAFETY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        return awaitGatedWrite(outcome)
    }

    private fun <T> awaitGatedWrite(outcome: CompletableFuture<ClipboardCall<T>>): ClipboardCall<T> {
        if (hasTimedOutOnce) onWriteWaitedAgain()
        hasTimedOutOnce = true
        if (clipboard.isWriteHeldBack()) return ClipboardCall.TimedOut
        return outcome.get(SAFETY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    }
}
