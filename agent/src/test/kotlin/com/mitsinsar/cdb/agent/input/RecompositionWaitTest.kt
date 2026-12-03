package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.agent.wait.RecomposerReading
import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

private const val CHANGE_COUNT_BEFORE = 7L
private const val UI_THREAD_TIMEOUT = "The app's UI thread did not answer within 5000 ms"

class RecompositionWaitTest {
    private var nowNanos = 0L
    private var sleepCount = 0

    @Test
    fun `waits until the recomposer applies a change`() {
        val changeCounts = ArrayDeque(listOf(CHANGE_COUNT_BEFORE, CHANGE_COUNT_BEFORE + 1))
        val wait = waitReading { readingOf(changeCounts.removeFirst()) }

        wait.awaitRecompositionSince(RecompositionMark.Counted(CHANGE_COUNT_BEFORE))

        assertEquals(1, sleepCount)
    }

    @Test
    fun `keeps waiting while the recomposer still has work`() {
        val readings =
            ArrayDeque(
                listOf(
                    readingOf(CHANGE_COUNT_BEFORE + 1, isIdle = false),
                    readingOf(CHANGE_COUNT_BEFORE + 2, isIdle = true),
                ),
            )
        val wait = waitReading { readings.removeFirst() }

        wait.awaitRecompositionSince(RecompositionMark.Counted(CHANGE_COUNT_BEFORE))

        assertEquals(1, sleepCount)
    }

    @Test
    fun `gives up waiting when nothing recomposes in time`() {
        val wait = waitReading { readingOf(CHANGE_COUNT_BEFORE) }

        wait.awaitRecompositionSince(RecompositionMark.Counted(CHANGE_COUNT_BEFORE))

        assertEquals(TimeUnit.MILLISECONDS.toNanos(LONGEST_STEP_SETTLE_MS), nowNanos)
    }

    @Test
    fun `does not wait when the recomposer cannot be read`() {
        val wait = waitReading { RecomposerRead.Unavailable }

        wait.awaitRecompositionSince(wait.mark())

        assertEquals(0, sleepCount)
    }

    @Test
    fun `stops waiting when the ui thread does not answer a read`() {
        val wait = waitReading { RecomposerRead.UiThreadTimedOut(UI_THREAD_TIMEOUT) }

        wait.awaitRecompositionSince(RecompositionMark.Counted(CHANGE_COUNT_BEFORE))

        assertEquals(0, sleepCount)
    }

    private fun waitReading(read: () -> RecomposerRead): RecompositionWait =
        RecompositionWait(read, { nowNanos }) { nanos ->
            sleepCount += 1
            nowNanos += nanos
        }

    private fun readingOf(
        changeCount: Long,
        isIdle: Boolean = true,
    ): RecomposerRead = RecomposerRead.Read(RecomposerReading(changeCount, isIdle))
}
