package dev.cdb.agent.wait

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val UI_THREAD_TIMEOUT = "The app's UI thread did not answer within 5000 ms"

class ComposeRecomposersTest {
    @Test
    fun `reports no compose yet until a compose window has been seen`() {
        val read = ComposeRecomposers { ComposeLoaderSearch.NotSeen }.read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }

    @Test
    fun `reports unavailable when the compose classes found lack the recomposer`() {
        val loader = ComposeRecomposersTest::class.java.classLoader

        val read = ComposeRecomposers { ComposeLoaderSearch.Found(loader) }.read()

        assertEquals(RecomposerRead.Unavailable, read)
    }

    @Test
    fun `reports the ui thread timeout when the search for a compose window times out`() {
        val read = ComposeRecomposers { ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT) }.read()

        assertEquals(RecomposerRead.UiThreadTimedOut(UI_THREAD_TIMEOUT), read)
    }

    @Test
    fun `searches again for a compose window after a timed-out search`() {
        val timedOut = ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT)
        val searches = mutableListOf(timedOut, ComposeLoaderSearch.NotSeen)
        val recomposers = ComposeRecomposers { searches.removeAt(0) }
        recomposers.read()

        val read = recomposers.read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }
}
