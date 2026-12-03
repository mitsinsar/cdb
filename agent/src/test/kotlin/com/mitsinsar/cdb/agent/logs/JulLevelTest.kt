package com.mitsinsar.cdb.agent.logs

import com.mitsinsar.cdb.protocol.response.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.logging.Level

class JulLevelTest {
    @Test
    fun `maps the standard levels`() {
        val levels =
            listOf(Level.SEVERE, Level.WARNING, Level.INFO, Level.CONFIG, Level.FINE, Level.FINER, Level.FINEST)

        val mapped = levels.map { level -> logLevelOf(level.intValue()) }

        assertEquals(
            listOf(
                LogLevel.ERROR,
                LogLevel.WARN,
                LogLevel.INFO,
                LogLevel.DEBUG,
                LogLevel.DEBUG,
                LogLevel.TRACE,
                LogLevel.TRACE,
            ),
            mapped,
        )
    }

    @Test
    fun `maps a custom level by its value`() {
        assertEquals(LogLevel.WARN, logLevelOf(julLevelValue = 950))
    }
}
