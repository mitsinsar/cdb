package com.mitsinsar.cdb.protocol.discovery

import com.mitsinsar.cdb.protocol.DecodeResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AgentArgumentsCodecTest {
    @Test
    fun `round trips a home and a name`() {
        val arguments = AgentArguments(cdbHome = "/home/me/.cdb", name = "My App")

        val decoded = AgentArgumentsCodec.decode(AgentArgumentsCodec.encode(arguments))

        assertEquals(DecodeResult.Decoded(arguments), decoded)
    }

    @Test
    fun `round-trips the launch id through the agent arguments`() {
        val arguments = AgentArguments(cdbHome = "/h", name = "Notes", launchId = "launch-1")

        val decoded = AgentArgumentsCodec.decode(AgentArgumentsCodec.encode(arguments))

        assertEquals(DecodeResult.Decoded(arguments), decoded)
    }

    @Test
    fun `decodes agent arguments written without a launch id`() {
        val decoded = AgentArgumentsCodec.decode("""{"cdbHome":"/h","name":"Notes"}""")

        assertEquals(DecodeResult.Decoded(AgentArguments(cdbHome = "/h", name = "Notes")), decoded)
    }

    @Test
    fun `leaves out the fields that are null`() {
        val text = AgentArgumentsCodec.encode(AgentArguments())

        assertEquals("{}", text)
    }

    @Test
    fun `reads no arguments as empty`() {
        val decoded = listOf(AgentArgumentsCodec.decode(null), AgentArgumentsCodec.decode("  "))

        assertEquals(List(2) { DecodeResult.Decoded(AgentArguments()) }, decoded)
    }

    @Test
    fun `ignores fields it does not know`() {
        val decoded = AgentArgumentsCodec.decode("""{"cdbHome":"/h","later":1}""")

        assertEquals(DecodeResult.Decoded(AgentArguments(cdbHome = "/h")), decoded)
    }

    @Test
    fun `rejects a home that is not a string`() {
        val reason = (AgentArgumentsCodec.decode("""{"cdbHome":5}""") as DecodeResult.Rejected).reason

        assertTrue("cdbHome" in reason, reason)
    }

    @Test
    fun `rejects text that is not a JSON object`() {
        val decoded = AgentArgumentsCodec.decode("home=/h")

        assertTrue(decoded is DecodeResult.Rejected)
    }

    @Test
    fun `escapes control characters in a name`() {
        val arguments = AgentArguments(name = "My\u0000App")

        val text = AgentArgumentsCodec.encode(arguments)

        assertFalse(text.contains('\u0000'))
        assertEquals(DecodeResult.Decoded(arguments), AgentArgumentsCodec.decode(text))
    }
}
