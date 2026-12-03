package com.mitsinsar.cdb.cli

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TerminalCheckTest {
    @Test
    fun `counts no terminal when there is no console`() {
        assertFalse(isTerminal(ConsoleKind.NONE))
    }

    @Test
    fun `counts no terminal when the console reports its output is redirected`() {
        assertFalse(isTerminal(ConsoleKind.REDIRECTED))
    }

    @Test
    fun `counts a terminal when the console reports one`() {
        assertTrue(isTerminal(ConsoleKind.TERMINAL))
    }

    @Test
    fun `counts a terminal when a console exists on a JDK that cannot tell`() {
        assertTrue(isTerminal(ConsoleKind.UNCHECKED))
    }
}
