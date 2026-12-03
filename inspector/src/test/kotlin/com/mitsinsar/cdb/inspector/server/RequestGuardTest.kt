package com.mitsinsar.cdb.inspector.server

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.HttpURLConnection

class RequestGuardTest {
    private val port = 53121
    private val token = PageToken.of("known-token")
    private val apiRequest = GuardedRequest("GET", "/api/session", "127.0.0.1:53121", "known-token")

    @Test
    fun `allows a page request without a token`() {
        val verdict = guard(apiRequest.copy(path = "/", token = null), port, token)

        assertEquals(GuardVerdict.Allowed, verdict)
    }

    @Test
    fun `refuses an api request without a token`() {
        val verdict = guard(apiRequest.copy(token = null), port, token)

        assertEquals(GuardVerdict.Refused(HttpURLConnection.HTTP_FORBIDDEN, ServerText.WRONG_TOKEN), verdict)
    }

    @Test
    fun `refuses an api request with another token`() {
        val verdict = guard(apiRequest.copy(token = "other-token"), port, token)

        assertEquals(GuardVerdict.Refused(HttpURLConnection.HTTP_FORBIDDEN, ServerText.WRONG_TOKEN), verdict)
    }

    @Test
    fun `refuses a foreign host`() {
        val verdicts =
            listOf("evil.example:53121", "127.0.0.1:80", "127.0.0.1").map { host ->
                guard(apiRequest.copy(host = host), port, token)
            } +
                guard(apiRequest.copy(host = null), port, token)

        val refused = GuardVerdict.Refused(HttpURLConnection.HTTP_FORBIDDEN, ServerText.foreignHost(port))
        assertEquals(List(4) { refused }, verdicts)
    }

    @Test
    fun `allows localhost and the loopback address with the port`() {
        val verdicts =
            listOf("127.0.0.1:53121", "localhost:53121").map { host ->
                guard(apiRequest.copy(host = host), port, token)
            }

        assertEquals(listOf(GuardVerdict.Allowed, GuardVerdict.Allowed), verdicts)
    }

    @Test
    fun `refuses a method other than get`() {
        val verdict = guard(apiRequest.copy(method = "POST"), port, token)

        assertEquals(GuardVerdict.Refused(HttpURLConnection.HTTP_BAD_METHOD, ServerText.ONLY_GET), verdict)
    }
}
