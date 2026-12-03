package com.mitsinsar.cdb.agent.screenshot

import com.mitsinsar.cdb.agent.edt.EDT_TIMEOUT_MS
import com.mitsinsar.cdb.agent.edt.EdtOutcome
import com.mitsinsar.cdb.agent.edt.EdtRun
import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.tree.FOCUS_ANNOUNCEMENT_LIMIT_MS
import com.mitsinsar.cdb.agent.tree.FocusAnnouncementRetry
import com.mitsinsar.cdb.agent.tree.TreeReader
import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.namedNode
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.tree.WindowTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.image.BufferedImage
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit

private const val TYPED_PASSWORD = "hunter2"

class TreeCaptureTest {
    private val passwordField = namedNode("Password", role = "password text").copy(value = TYPED_PASSWORD)
    private val window = WindowTree(0, "Main", namedNode(null, listOf(passwordField), role = "frame"))
    private val shotImage = BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)
    private var nowNanos = 0L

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

    @Test
    fun `takes the shot again when the first read was during a focus announcement`() {
        val shots = ConcurrentLinkedQueue(listOf(shotWith(isFocusBeingAnnounced = true), shotWith()))

        val outcome = captureWithClock().runAfterAnnouncement { shots.remove() }

        assertEquals(EdtOutcome.Done(shotWith()), outcome)
    }

    @Test
    fun `keeps the announced shot when the announcement outlasts the limit`() {
        val announced = shotWith(isFocusBeingAnnounced = true)

        val outcome = captureWithClock().runAfterAnnouncement { announced }

        assertEquals(EdtOutcome.Done(announced), outcome)
        assertEquals(TimeUnit.MILLISECONDS.toNanos(FOCUS_ANNOUNCEMENT_LIMIT_MS), nowNanos)
    }

    private fun captureWithClock(): TreeCapture =
        TreeCapture(
            EdtRunner(EDT_TIMEOUT_MS, System::nanoTime),
            TreeReader { _, _ -> windowsRead() },
            FocusAnnouncementRetry(nanoTime = { nowNanos }, sleepNanos = { nanos -> nowNanos += nanos }),
        )

    private fun shotWith(isFocusBeingAnnounced: Boolean = false): WindowShot.Captured {
        val tree = CapturedTree(window, isComplete = !isFocusBeingAnnounced, isFocusBeingAnnounced)
        return WindowShot.Captured(shotImage, CaptureMethod.SKIKO_SNAPSHOT, scale = 1.0, tree)
    }
}
