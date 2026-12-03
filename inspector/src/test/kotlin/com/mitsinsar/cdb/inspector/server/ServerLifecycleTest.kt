package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.inspector.CAPTURE_ENDED
import com.mitsinsar.cdb.inspector.CAPTURE_STARTED
import com.mitsinsar.cdb.inspector.FakeSnapshotSource
import com.mitsinsar.cdb.inspector.InspectorStart
import com.mitsinsar.cdb.inspector.startInspector
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.http.HttpResponse
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val WAIT_SECONDS = 10L

class ServerLifecycleTest {
    private val fixture = ServerFixture()
    private val source = FakeSnapshotSource()

    @AfterEach
    fun stopServers() {
        fixture.stopAll()
    }

    @Test
    fun `runs one capture at a time`() {
        val gate = CountDownLatch(1)
        val gatedSource = FakeSnapshotSource(gate).apply { nextCapture = sampleCapture }
        val port = fixture.start(gatedSource)
        val client = fixture.client

        val first = client.sendAsync(fixture.withToken(port, "/api/snapshot"), HttpResponse.BodyHandlers.ofString())
        assertTrue(gatedSource.captureStarted.await(WAIT_SECONDS, TimeUnit.SECONDS))
        val second = client.sendAsync(fixture.withToken(port, "/api/snapshot"), HttpResponse.BodyHandlers.ofString())
        gate.countDown()
        listOf(first, second).forEach { response -> response.get(WAIT_SECONDS, TimeUnit.SECONDS) }

        assertEquals(listOf(CAPTURE_STARTED, CAPTURE_ENDED, CAPTURE_STARTED, CAPTURE_ENDED), gatedSource.events)
    }

    @Test
    fun `frees its port when closed`() {
        val port = fixture.start(source)

        fixture.stopAll()

        assertThrows<ConnectException> {
            Socket().use { socket -> socket.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port)) }
        }
    }

    @Test
    fun `binds only the loopback address it prints`() {
        val server = fixture.server(source)

        server.start()

        assertEquals("127.0.0.1", server.boundAddress().hostAddress)
    }

    @Test
    fun `prints the loopback address with its port and token`() {
        val started = startInspector(setupWith(source)) as InspectorStart.Started

        started.inspector.use { inspector ->
            val address = URI(inspector.url)
            assertEquals("127.0.0.1", address.host)
            assertEquals(inspector.port, address.port)
            assertTrue(Regex("token=[A-Za-z0-9_-]{43}").matches(address.fragment), address.fragment)
        }
    }

    @Test
    fun `answers the api with the token in its address`() {
        val started = startInspector(setupWith(source)) as InspectorStart.Started

        val status =
            started.inspector.use { inspector ->
                val token = URI(inspector.url).fragment.removePrefix("token=")
                val request = fixture.requestFor(inspector.port, "/api/session").header(TOKEN_HEADER, token).build()
                fixture.client.send(request, HttpResponse.BodyHandlers.ofString()).statusCode()
            }

        assertEquals(200, status)
    }
}
