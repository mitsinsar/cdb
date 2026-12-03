package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SelectorCodecTest {
    private fun roundTrip(target: TapTarget): DecodeResult<Request> =
        RequestCodec.decode(RequestCodec.encode(request(target)))

    private fun request(target: TapTarget) =
        Request(
            id = 7L,
            token = "secret",
            protocolVersion = ProtocolVersion.CURRENT,
            command = Command.Tap(target, window = null),
        )

    private fun assertRoundTrips(target: TapTarget) {
        assertEquals(DecodeResult.Decoded(request(target)), roundTrip(target))
    }

    private fun tapLine(target: String) =
        """{"id":7,"token":"secret","protocolVersion":1,"command":"tap","target":$target}"""

    @Test
    fun `round-trips a text target with a role`() {
        assertRoundTrips(TapTarget.ByText("Save", TextMatch.EXACT, index = null, role = "button"))
    }

    @Test
    fun `round-trips a regex text target`() {
        assertRoundTrips(TapTarget.ByText("^Sa.e$", TextMatch.REGEX, index = 1))
    }

    @Test
    fun `round-trips a tag target with a role`() {
        assertRoundTrips(TapTarget.ByTag("save_button", index = null, role = "button"))
    }

    @Test
    fun `round-trips a role target`() {
        assertRoundTrips(TapTarget.ByRole("check box", index = 2))
    }

    @Test
    fun `writes a regex match as regex`() {
        val line = RequestCodec.encode(request(TapTarget.ByText("a", TextMatch.REGEX, index = null)))

        assertTrue(""""match":"regex"""" in line)
    }

    @Test
    fun `leaves the role out when there is none`() {
        val line = RequestCodec.encode(request(TapTarget.ByText("Save", TextMatch.EXACT, index = null)))

        assertTrue("role" !in line)
    }

    @Test
    fun `decodes a target without a role as before`() {
        val decoded = RequestCodec.decode(tapLine("""{"kind":"text","text":"Save","match":"exact"}"""))

        val expected = TapTarget.ByText("Save", TextMatch.EXACT, index = null, role = null)
        assertEquals(DecodeResult.Decoded(request(expected)), decoded)
    }

    @Test
    fun `rejects a regex that does not compile`() {
        val decoded = RequestCodec.decode(tapLine("""{"kind":"text","text":"a(","match":"regex"}"""))

        assertTrue((decoded as DecodeResult.Rejected).reason.contains("target"))
    }

    @Test
    fun `rejects a pattern longer than the limit`() {
        val pattern = "a".repeat(REGEX_MAX_PATTERN_LENGTH + 1)

        val decoded = RequestCodec.decode(tapLine("""{"kind":"text","text":"$pattern","match":"regex"}"""))

        assertTrue((decoded as DecodeResult.Rejected).reason.contains("target"))
    }

    @Test
    fun `rejects a blank role on a role target`() {
        val decoded = RequestCodec.decode(tapLine("""{"kind":"role","role":"  "}"""))

        assertTrue((decoded as DecodeResult.Rejected).reason.contains("role"))
    }

    @Test
    fun `rejects a blank role on a text target`() {
        val decoded = RequestCodec.decode(tapLine("""{"kind":"text","text":"Save","match":"exact","role":""}"""))

        assertTrue((decoded as DecodeResult.Rejected).reason.contains("role"))
    }

    @Test
    fun `rejects a blank role on a tag target`() {
        val decoded = RequestCodec.decode(tapLine("""{"kind":"tag","tag":"save","role":" "}"""))

        assertTrue((decoded as DecodeResult.Rejected).reason.contains("role"))
    }
}
