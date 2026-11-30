package dev.cdb.agent.wait

import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.RecomposerInfo
import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRunner
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.EventQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val UI_THREAD_TIMEOUT = "The app's UI thread did not answer within 5000 ms"
private const val SHORT_TIMEOUT_MS = 100L
private const val TEST_WAIT_MS = 5_000L

class ComposeRecomposersTest {
    private class ThreadRecordingRecomposerInfo : RecomposerInfo {
        val readsOnUiThread = mutableListOf<Boolean>()

        override val hasPendingWork: Boolean
            get() = recordRead(false)

        override val changeCount: Long
            get() = recordRead(0L)

        private fun <T> recordRead(value: T): T {
            readsOnUiThread += EventQueue.isDispatchThread()
            return value
        }
    }

    private val loaderWithRecomposer = ComposeRecomposersTest::class.java.classLoader
    private val edtRunner = EdtRunner(EDT_TIMEOUT_MS, System::nanoTime)

    @AfterEach
    fun stopRunningRecomposers() {
        Recomposer.runningRecomposers.value = emptySet()
    }

    @Test
    fun `reports no compose yet until a compose window has been seen`() {
        val read = ComposeRecomposers({ ComposeLoaderSearch.NotSeen }, edtRunner).read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }

    @Test
    fun `reports unavailable when the compose classes found lack the recomposer`() {
        val loaderWithoutRecomposer = ClassLoader.getPlatformClassLoader()

        val read = ComposeRecomposers({ ComposeLoaderSearch.Found(loaderWithoutRecomposer) }, edtRunner).read()

        assertEquals(RecomposerRead.Unavailable, read)
    }

    @Test
    fun `reports the ui thread timeout when the search for a compose window times out`() {
        val read = ComposeRecomposers({ ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT) }, edtRunner).read()

        assertEquals(RecomposerRead.UiThreadTimedOut(UI_THREAD_TIMEOUT), read)
    }

    @Test
    fun `searches again for a compose window after a timed-out search`() {
        val timedOut = ComposeLoaderSearch.UiThreadTimedOut(UI_THREAD_TIMEOUT)
        val searches = mutableListOf(timedOut, ComposeLoaderSearch.NotSeen)
        val recomposers = ComposeRecomposers({ searches.removeAt(0) }, edtRunner)
        recomposers.read()

        val read = recomposers.read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }

    @Test
    fun `reads the recomposer on the ui thread`() {
        val info = ThreadRecordingRecomposerInfo()
        Recomposer.runningRecomposers.value = setOf(info)

        ComposeRecomposers({ ComposeLoaderSearch.Found(loaderWithRecomposer) }, edtRunner).read()

        assertEquals(listOf(true, true), info.readsOnUiThread)
    }

    @Test
    fun `reports the ui thread timeout when the ui thread does not answer the read`() {
        Recomposer.runningRecomposers.value = setOf(ThreadRecordingRecomposerInfo())
        val runner = EdtRunner(SHORT_TIMEOUT_MS, System::nanoTime)
        val releaseUiThread = CountDownLatch(1)
        EventQueue.invokeLater { releaseUiThread.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) }

        val read = ComposeRecomposers({ ComposeLoaderSearch.Found(loaderWithRecomposer) }, runner).read()
        releaseUiThread.countDown()

        assertEquals(RecomposerRead.UiThreadTimedOut(runner.timeoutMessage), read)
    }
}
