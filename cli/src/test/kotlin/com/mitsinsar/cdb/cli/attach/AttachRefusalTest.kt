package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AttachRefusalTest {
    @Test
    fun `reads attach turned off from the JDK message`() {
        val refusal = refusalOf("The VM does not support the attach mechanism")

        assertEquals(AttachRefusal.AttachDisabled, refusal)
    }

    @Test
    fun `reads dynamic loading turned off from the JDK message`() {
        val message =
            "Failed to load agent library: Dynamic agent loading is not enabled. " +
                "Use -XX:+EnableDynamicAgentLoading to launch target VM."

        assertEquals(AttachRefusal.DynamicLoadingDisabled, refusalOf(message))
    }

    @Test
    fun `reads a missing java instrument module from the JDK message`() {
        val message = "Failed to load agent library: java.lang.module.FindException: Module java.instrument not found"

        assertEquals(AttachRefusal.NoInstrument, refusalOf(message))
    }

    @Test
    fun `keeps an unknown message as the reason`() {
        assertEquals(AttachRefusal.Other("Premature EOF"), refusalOf("Premature EOF"))
    }

    @Test
    fun `says no reason was given when there is no message`() {
        assertEquals(AttachRefusal.Other("no reason given"), refusalOf(null))
    }
}
