package com.mitsinsar.cdb.agent.clipboard

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.datatransfer.Transferable
import java.util.concurrent.CountDownLatch

private const val SHORT_TIMEOUT_MS = 50L
private const val LONG_TIMEOUT_MS = 5_000L

class ClipboardAccessTest {
    private val unusedClipboard =
        object : SystemClipboard {
            override fun contents(): Transferable? = null

            override fun replace(contents: Transferable) = Unit
        }

    @Test
    fun `answers done with the value the work returns`() {
        val access = ClipboardAccess(unusedClipboard, TimedClipboardWait(LONG_TIMEOUT_MS))

        val call = access.call { clipboard -> clipboard.contents() }

        assertEquals(ClipboardCall.Done(null), call)
    }

    @Test
    fun `answers timed out when the clipboard blocks`() {
        val release = CountDownLatch(1)
        val blockingClipboard =
            object : SystemClipboard {
                override fun contents(): Transferable? = release.await().let { null }

                override fun replace(contents: Transferable) = Unit
            }
        val access = ClipboardAccess(blockingClipboard, TimedClipboardWait(SHORT_TIMEOUT_MS))

        val call = access.call { clipboard -> clipboard.contents() }
        release.countDown()

        assertEquals(ClipboardCall.TimedOut, call)
    }

    @Test
    fun `answers failed with the exception`() {
        val failure = IllegalStateException("clipboard is busy")
        val access = ClipboardAccess(unusedClipboard, TimedClipboardWait(LONG_TIMEOUT_MS))

        val call = access.call { throw failure }

        assertEquals(ClipboardCall.Failed(failure), call)
    }

    @Test
    fun `runs off the calling thread`() {
        val access = ClipboardAccess(unusedClipboard, TimedClipboardWait(LONG_TIMEOUT_MS))

        val call = access.call { Thread.currentThread() }

        val workThread = (call as ClipboardCall.Done).value
        assertNotEquals(Thread.currentThread(), workThread)
        assertEquals("cdb-clipboard", workThread.name)
        assertTrue(workThread.isDaemon)
    }
}
