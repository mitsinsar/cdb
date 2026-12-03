package com.mitsinsar.cdb.agent.window

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.awt.Frame

class FrameExtendedStateTest {
    @Test
    fun `keeps the maximised bits when minimising`() {
        val state = minimisedState(Frame.MAXIMIZED_BOTH)

        assertEquals(Frame.MAXIMIZED_BOTH or Frame.ICONIFIED, state)
    }

    @Test
    fun `keeps the maximised bits when leaving minimised`() {
        val state = unminimisedState(Frame.MAXIMIZED_BOTH or Frame.ICONIFIED)

        assertEquals(Frame.MAXIMIZED_BOTH, state)
    }
}
