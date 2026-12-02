package dev.cdb.inspector.server

import dev.cdb.inspector.FakeSnapshotSource
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class GuardOverHttpTest {
    private val fixture = ServerFixture()
    private val source = FakeSnapshotSource()

    @AfterEach
    fun stopServers() {
        fixture.stopAll()
    }

    @Test
    fun `refuses a foreign host over a raw socket`() {
        val port = fixture.start(source)

        val answer = rawGet(port, "/api/session", host = "evil.example:$port")

        assertEquals(403, statusOf(answer))
        assertTrue(ServerText.foreignHost(port) in answer, answer)
    }

    @Test
    fun `answers not found for an unknown path`() {
        val port = fixture.start(source)

        val response = fixture.get(port, "/x")

        assertEquals(404, response.statusCode())
        assertEquals("""{"error":"Nothing at /x. The inspector serves its page at /."}""", response.body())
    }

    @Test
    fun `answers method not allowed for post`() {
        val port = fixture.start(source)
        val request = fixture.requestFor(port, "/api/session").POST(HttpRequest.BodyPublishers.ofString("{}")).build()

        val response = fixture.client.send(request, HttpResponse.BodyHandlers.ofString())

        assertEquals(405, response.statusCode())
        assertEquals("GET", response.headers().firstValue("Allow").orElse(""))
    }

    @Test
    fun `answers a head request with no body and no server warning`() {
        val port = fixture.start(source)

        val answered = withServerWarnings { rawRequest(RawRequest("HEAD", port, "/api/session", "127.0.0.1:$port")) }

        assertEquals(405, statusOf(answered.result))
        assertEquals("", bodyOf(answered.result))
        assertEquals(emptyList<String>(), answered.warnings)
    }

    @Test
    fun `sends no cross-origin header`() {
        source.nextCapture = sampleCapture
        val port = fixture.start(source)
        val request = fixture.requestFor(port, "/api/snapshot").header("Origin", "http://evil.example").build()

        val response = fixture.client.send(request, HttpResponse.BodyHandlers.ofString())

        val names =
            response
                .headers()
                .map()
                .keys
                .map { name -> name.lowercase() }
        assertFalse(names.any { name -> name.startsWith("access-control-") }, names.toString())
    }
}
