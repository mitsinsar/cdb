package com.mitsinsar.cdb.agent.wait

import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.RecomposerInfo
import androidx.compose.runtime.StateFlow
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val UI_THREAD_TIMEOUT = "The app's UI thread did not answer within 5000 ms"
private const val CHANGE_COUNT = 3L

class ComposeRecomposersTest {
    private class LockFreeRecomposerInfo(
        recomposerState: Recomposer.State,
    ) : RecomposerInfo {
        override val state = StateFlow(recomposerState)

        override val hasPendingWork: Boolean
            get() = error("hasPendingWork takes the recomposer's locks")

        override val changeCount: Long = CHANGE_COUNT
    }

    private val loaderWithRecomposer = ComposeRecomposersTest::class.java.classLoader

    @AfterEach
    fun stopRunningRecomposers() {
        Recomposer.runningRecomposers.value = emptySet()
    }

    @Test
    fun `reports no compose yet until a compose window has been seen`() {
        val read = ComposeRecomposers({ ComposeLoaderSearch.NotSeen }).read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }

    @Test
    fun `reports unavailable when the compose classes found lack the recomposer`() {
        val loaderWithoutRecomposer = ClassLoader.getPlatformClassLoader()

        val read = ComposeRecomposers({ ComposeLoaderSearch.Found(loaderWithoutRecomposer) }).read()

        assertEquals(RecomposerRead.Unavailable, read)
    }

    @Test
    fun `reports the ui thread timeout when the search for a compose window times out`() {
        val read = ComposeRecomposers({ ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT) }).read()

        assertEquals(RecomposerRead.UiThreadTimedOut(UI_THREAD_TIMEOUT), read)
    }

    @Test
    fun `searches again for a compose window after a timed-out search`() {
        val timedOut = ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT)
        val searches = mutableListOf(timedOut, ComposeLoaderSearch.NotSeen)
        val recomposers = ComposeRecomposers({ searches.removeAt(0) })
        recomposers.read()

        val read = recomposers.read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }

    @Test
    fun `reads pending work from the recomposer's state without taking its locks`() {
        Recomposer.runningRecomposers.value = setOf(LockFreeRecomposerInfo(Recomposer.State.PendingWork))

        val read = readRunningRecomposers()

        assertEquals(RecomposerRead.Read(RecomposerReading(CHANGE_COUNT, isIdle = false)), read)
    }

    @Test
    fun `reads a recomposer with no work as idle`() {
        Recomposer.runningRecomposers.value = setOf(LockFreeRecomposerInfo(Recomposer.State.Idle))

        val read = readRunningRecomposers()

        assertEquals(RecomposerRead.Read(RecomposerReading(CHANGE_COUNT, isIdle = true)), read)
    }

    @Test
    fun `counts a recomposer that has work before it runs as busy`() {
        Recomposer.runningRecomposers.value = setOf(LockFreeRecomposerInfo(Recomposer.State.InactivePendingWork))

        val read = readRunningRecomposers()

        assertEquals(RecomposerRead.Read(RecomposerReading(CHANGE_COUNT, isIdle = false)), read)
    }

    private fun readRunningRecomposers(): RecomposerRead =
        ComposeRecomposers({ ComposeLoaderSearch.Found(loaderWithRecomposer) }).read()
}
