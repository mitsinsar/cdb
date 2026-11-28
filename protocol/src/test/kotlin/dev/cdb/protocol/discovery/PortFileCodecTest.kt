package dev.cdb.protocol.discovery

import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.tree.parseObject
import org.junit.jupiter.api.Assertions.assertEquals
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
}
