package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val JAR = "/a/agent.jar"
private const val OPTIONS_WITH_E_DIAERESIS = "{\"name\":\"Zoë\"}"
private const val JAR_BYTES = 12
private const val EQUALS_SIGN_BYTES = 1
private const val OPTIONS_BYTES = 15

class AttachArgumentLimitTest {
    @Test
    fun `counts the jar, the equals sign and the options in UTF-8 bytes`() {
        val bytes = attachArgumentBytes(JAR, OPTIONS_WITH_E_DIAERESIS)

        assertEquals(JAR_BYTES + EQUALS_SIGN_BYTES + OPTIONS_BYTES, bytes)
    }
}
