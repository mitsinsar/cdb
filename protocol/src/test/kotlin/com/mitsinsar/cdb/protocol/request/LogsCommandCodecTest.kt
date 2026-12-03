package com.mitsinsar.cdb.protocol.request

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.ProtocolVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LogsCommandCodecTest {
    private fun decodeLogs(
        after: Long,
        limit: Int,
    ): DecodeResult<Request> {
        val line =
            """{"id":7,"token":"secret","protocolVersion":${ProtocolVersion.CURRENT},""" +
                """"command":"logs","after":$after,"limit":$limit}"""
        return RequestCodec.decode(line)
    }

    private fun rejectionOf(decoded: DecodeResult<Request>): String = (decoded as DecodeResult.Rejected).reason

    @Test
    fun `round trips a logs request`() {
        val request = Request(7L, "secret", ProtocolVersion.CURRENT, Command.Logs(after = 12L, limit = 500))

        val decoded = RequestCodec.decode(RequestCodec.encode(request))

        assertEquals(DecodeResult.Decoded(request), decoded)
    }

    @Test
    fun `rejects a limit of zero`() {
        assertTrue(rejectionOf(decodeLogs(after = 0L, limit = 0)).contains("limit"))
    }

    @Test
    fun `rejects a limit over the maximum`() {
        assertTrue(rejectionOf(decodeLogs(after = 0L, limit = LOGS_MAX_LIMIT + 1)).contains("limit"))
    }

    @Test
    fun `rejects a negative after`() {
        assertTrue(rejectionOf(decodeLogs(after = -1L, limit = 10)).contains("after"))
    }
}
