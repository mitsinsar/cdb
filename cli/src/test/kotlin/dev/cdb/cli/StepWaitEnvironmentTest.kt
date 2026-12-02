package dev.cdb.cli

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class StepWaitEnvironmentTest {
    @Test
    fun `shows no wait progress inside a step`() {
        val environment = stepWaitEnvironment()

        assertFalse(environment.isStderrTerminal)
    }
}
