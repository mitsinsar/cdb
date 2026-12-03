package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch

private const val GENEROUS_MS = 10_000L
private const val BRIEF_MS = 50L

class BoundedRunTest {
    @Test
    fun `returns the value when the action finishes in time`() {
        val bounded = runWithin(GENEROUS_MS) { "done" }

        assertEquals(Bounded.Finished("done"), bounded)
    }

    @Test
    fun `times out a slow action`() {
        val release = CountDownLatch(1)

        val bounded = runWithin(BRIEF_MS) { release.await() }
        release.countDown()

        assertEquals(Bounded.TimedOut, bounded)
    }

    @Test
    fun `rethrows what the action throws`() {
        val error = assertThrows(IllegalStateException::class.java) { runWithin(GENEROUS_MS) { error("broken") } }

        assertEquals("broken", error.message)
    }
}
