package dev.cdb.agent.screenshot

import dev.cdb.agent.edt.EDT_TIMEOUT_MS
import dev.cdb.agent.edt.EdtRun
import dev.cdb.agent.edt.EdtRunner
import dev.cdb.agent.tree.FocusAnnouncementRetry
import dev.cdb.agent.tree.TreeReader
import dev.cdb.agent.tree.WindowRead
import dev.cdb.agent.tree.namedNode
import dev.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val TYPED_PASSWORD = "hunter2"

class TreeCaptureTest {
    private val passwordField = namedNode("Password", role = "password text").copy(value = TYPED_PASSWORD)
    private val window = WindowTree(0, "Main", namedNode(null, listOf(passwordField), role = "frame"))

    private fun captureReading(read: WindowRead): TreeCapture =
        TreeCapture(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            TreeReader { _, _ -> read },
            FocusAnnouncementRetry(nanoTime = { 0L }, sleepNanos = {}),
        )

    private fun windowsRead(
        isComplete: Boolean = true,
        isFocusBeingAnnounced: Boolean = false,
    ): WindowRead.Windows = WindowRead.Windows(listOf(window), true, isComplete, isFocusBeingAnnounced)

    @Test
    fun `masks password values in the captured tree`() {
        val captured = captureReading(windowsRead()).readWindow(0, EdtRun(deadlineNanos = 0L))

        assertEquals(
            "***",
            captured.tree
                ?.root
                ?.children
                ?.single()
                ?.value,
        )
    }

    @Test
    fun `reports the tree incomplete when the read was during a focus announcement`() {
        val read = windowsRead(isComplete = true, isFocusBeingAnnounced = true)

        val captured = captureReading(read).readWindow(0, EdtRun(deadlineNanos = 0L))

        assertFalse(captured.isComplete)
    }

    @Test
    fun `reports a complete read as complete with its window`() {
        val captured = captureReading(windowsRead()).readWindow(0, EdtRun(deadlineNanos = 0L))

        assertTrue(captured.isComplete)
        assertEquals(0, captured.tree?.index)
    }

    @Test
    fun `reports a read the walk budget cut short as incomplete with what it read`() {
        val captured = captureReading(windowsRead(isComplete = false)).readWindow(0, EdtRun(deadlineNanos = 0L))

        assertFalse(captured.isComplete)
        assertEquals(0, captured.tree?.index)
    }
}
