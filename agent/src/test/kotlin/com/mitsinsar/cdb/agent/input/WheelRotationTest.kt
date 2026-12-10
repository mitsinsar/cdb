package com.mitsinsar.cdb.agent.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WheelRotationTest {
    @Test
    fun `turns five notches per step on macos`() {
        val rotation = wheelRotationPerStep("Mac OS X")

        assertEquals(5, rotation)
    }

    @Test
    fun `turns five notches per step on windows`() {
        val rotation = wheelRotationPerStep("Windows 11")

        assertEquals(5, rotation)
    }

    @Test
    fun `turns four notches per step on linux`() {
        val rotation = wheelRotationPerStep("Linux")

        assertEquals(4, rotation)
    }
}
