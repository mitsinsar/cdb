package com.mitsinsar.cdb.protocol.discovery

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.tree.parseObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PortFileCodecTest {
    private val portFile =
        PortFile(
            pid = 4242L,
            port = 51234,
            token = "secret",
            name = "SampleApp",
            agentVersion = "0.1.0",
            protocolVersion = 1,
            startedAt = "2026-11-29T10:00:00Z",
        )

    @Test
    fun `writes port file fields with their contract names`() {
        val keys = parseObject(PortFileCodec.encode(portFile)).fields.keys

        val expected = setOf("pid", "port", "token", "name", "agentVersion", "protocolVersion", "startedAt")
        assertEquals(expected, keys)
    }

    @Test
    fun `writes the launch id in the port file only when present`() {
        val withId = parseObject(PortFileCodec.encode(portFile.copy(launchId = "abc"))).fields.keys

        assertTrue("launchId" in withId)
        assertFalse("launchId" in parseObject(PortFileCodec.encode(portFile)).fields.keys)
    }

    @Test
    fun `round-trips a port file with a launch id`() {
        val launched = portFile.copy(launchId = "abc")

        assertEquals(DecodeResult.Decoded(launched), PortFileCodec.decode(PortFileCodec.encode(launched)))
    }

    @Test
    fun `round-trips a port file`() {
        val decoded = PortFileCodec.decode(PortFileCodec.encode(portFile))

        assertEquals(DecodeResult.Decoded(portFile), decoded)
    }

    @Test
    fun `rejects a port file without a port`() {
        val line = PortFileCodec.encode(portFile).replace("\"port\":51234,", "")

        val reason = (PortFileCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("port" in reason, reason)
    }

    @Test
    fun `rejects a port file whose port is zero`() {
        val reason =
            (
                PortFileCodec.decode(
                    PortFileCodec.encode(portFile.copy(port = 0)),
                ) as DecodeResult.Rejected
            ).reason

        assertTrue("port" in reason, reason)
    }

    @Test
    fun `rejects a port file whose port is above the highest port`() {
        val line = PortFileCodec.encode(portFile.copy(port = 65_536))

        val reason = (PortFileCodec.decode(line) as DecodeResult.Rejected).reason

        assertTrue("port" in reason, reason)
    }

    @Test
    fun `accepts the highest port`() {
        val highest = portFile.copy(port = 65_535)

        assertEquals(DecodeResult.Decoded(highest), PortFileCodec.decode(PortFileCodec.encode(highest)))
    }

    @Test
    fun `writes attached only when true`() {
        val launched = parseObject(PortFileCodec.encode(portFile)).fields.keys
        val attachedText = PortFileCodec.encode(portFile.copy(isAttached = true))

        assertFalse("attached" in launched)
        assertTrue(""""attached":true""" in attachedText, attachedText)
    }

    @Test
    fun `reads a port file without attached as launched`() {
        val slice2Text =
            """{"pid":4242,"port":51234,"token":"secret","name":"SampleApp","agentVersion":"0.1.0",""" +
                """"protocolVersion":1,"startedAt":"2026-11-29T10:00:00Z","launchId":"abc"}"""

        val decoded = PortFileCodec.decode(slice2Text) as DecodeResult.Decoded

        assertFalse(decoded.value.isAttached)
    }

    @Test
    fun `round trips an attached port file`() {
        val attached = portFile.copy(isAttached = true)

        assertEquals(DecodeResult.Decoded(attached), PortFileCodec.decode(PortFileCodec.encode(attached)))
    }
}
