package com.mitsinsar.cdb.agent.wait

import androidx.compose.ui.awt.ComposePanel
import androidx.compose.ui.awt.ComposeWindow
import com.mitsinsar.cdb.agent.edt.EdtRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.awt.Container
import java.awt.EventQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val SHORT_TIMEOUT_MS = 100L
private const val TEST_WAIT_MS = 5_000L

class ComposeWindowClassLoaderTest {
    private class AppWindow : ComposeWindow()

    private class AppPanel : ComposePanel()

    @Test
    fun `finds compose's class loader through a subclass of a compose window`() {
        val loader = composeClassLoaderOf(listOf(Container(), AppWindow()))

        assertEquals(ComposeWindow::class.java.classLoader, loader)
    }

    @Test
    fun `finds compose's class loader through a compose panel inside a plain window`() {
        val plainWindow = Container().apply { add(Container().apply { add(AppPanel()) }) }

        val loader = composeClassLoaderOf(listOf(plainWindow))

        assertEquals(ComposePanel::class.java.classLoader, loader)
    }

    @Test
    fun `finds no class loader when no window holds compose`() {
        val loader = composeClassLoaderOf(listOf(Container().apply { add(Container()) }))

        assertNull(loader)
    }

    @Test
    fun `reports a timed-out search when the ui thread does not answer`() {
        val runner = EdtRunner(SHORT_TIMEOUT_MS, System::nanoTime)
        val releaseUiThread = CountDownLatch(1)
        EventQueue.invokeLater { releaseUiThread.await(TEST_WAIT_MS, TimeUnit.MILLISECONDS) }

        val search = ComposeWindowClassLoader(runner).find()
        releaseUiThread.countDown()

        assertEquals(ComposeLoaderSearch.UiThreadTimedOut(runner.timeoutMessage), search)
    }
}
