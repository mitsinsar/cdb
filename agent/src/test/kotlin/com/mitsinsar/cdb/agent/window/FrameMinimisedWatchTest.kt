package com.mitsinsar.cdb.agent.window

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Frame
import java.awt.event.WindowStateListener

class FrameMinimisedWatchTest {
    @Test
    fun `has reached the state the frame was already in`() {
        val watch = FrameMinimisedWatch(wasMinimised = false) {}

        assertTrue(watch.hasReached(isMinimised = false))
    }

    @Test
    fun `has not reached minimised before the system reports it`() {
        val watch = FrameMinimisedWatch(wasMinimised = false) {}

        assertFalse(watch.hasReached(isMinimised = true))
    }

    @Test
    fun `has reached minimised when the system reports it`() {
        val watch = FrameMinimisedWatch(wasMinimised = false) {}

        watch.report(Frame.MAXIMIZED_BOTH or Frame.ICONIFIED)

        assertTrue(watch.hasReached(isMinimised = true))
    }

    @Test
    fun `stops watching with its own listener`() {
        val stopped = mutableListOf<WindowStateListener>()
        val watch = FrameMinimisedWatch(wasMinimised = true) { listener -> stopped += listener }

        watch.stop()

        assertEquals(listOf<WindowStateListener>(watch), stopped)
    }
}
