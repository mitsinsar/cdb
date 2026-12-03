package com.mitsinsar.cdb.cli.launch.gradle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GroovyLiteralTest {
    @Test
    fun `escapes newlines and carriage returns`() {
        assertEquals("'one\\ntwo\\rthree'", groovyLiteral("one\ntwo\rthree"))
    }
}
