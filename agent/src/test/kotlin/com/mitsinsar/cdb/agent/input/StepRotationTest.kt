package com.mitsinsar.cdb.agent.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val SHORT_PANE = 200.0
private const val TALL_PANE = 1_000.0

class StepRotationTest {
    @Test
    fun `turns five notches per step on macos whatever the pane`() {
        val rotation = stepRotationOf("Mac OS X")

        assertEquals(listOf(5.0, 5.0), listOf(rotation.notchesFor(SHORT_PANE), rotation.notchesFor(TALL_PANE)))
    }

    @Test
    fun `turns four notches per step on linux whatever the pane`() {
        val rotation = stepRotationOf("Linux")

        assertEquals(listOf(4.0, 4.0), listOf(rotation.notchesFor(SHORT_PANE), rotation.notchesFor(TALL_PANE)))
    }

    @Test
    fun `turns fewer notches per step in a taller pane on windows`() {
        val rotation = stepRotationOf("Windows 11")

        assertEquals(listOf(5.0, 1.0), listOf(rotation.notchesFor(SHORT_PANE), rotation.notchesFor(TALL_PANE)))
    }

    @Test
    fun `turns five notches per step on windows when the pane has no size`() {
        val rotation = stepRotationOf("Windows 11")

        assertEquals(5.0, rotation.notchesFor(0.0))
    }
}
