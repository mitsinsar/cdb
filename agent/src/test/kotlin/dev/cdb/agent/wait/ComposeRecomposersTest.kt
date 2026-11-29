package dev.cdb.agent.wait

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ComposeRecomposersTest {
    @Test
    fun `reads nothing until a compose window has been seen`() {
        val reading = ComposeRecomposers { null }.read()

        assertNull(reading)
    }
}
