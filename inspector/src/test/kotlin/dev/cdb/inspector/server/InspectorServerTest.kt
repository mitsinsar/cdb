package dev.cdb.inspector.server

import dev.cdb.inspector.CAPTURE_ENDED
import dev.cdb.inspector.CAPTURE_STARTED
import dev.cdb.inspector.Capture
import dev.cdb.inspector.FakeSnapshotSource
import dev.cdb.inspector.InspectorSession
import dev.cdb.inspector.InspectorSetup
import dev.cdb.inspector.InspectorStart
import dev.cdb.inspector.WindowListing
import dev.cdb.inspector.sampleScreenshot
import dev.cdb.inspector.sampleWindow
import dev.cdb.inspector.sampleWording
import dev.cdb.inspector.startInspector
import dev.cdb.protocol.request.WindowSelector
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

private const val TOKEN = "known-token"
private const val CAPTURE_MS = 118L
private const val WAIT_SECONDS = 10L

class InspectorServerTest {
    private val client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
    private val source = FakeSnapshotSource()
    private val servers = mutableListOf<InspectorServer>()
    private val sampleCapture = Capture.Taken("Sample (pid 4812)", sampleScreenshot(sampleWindow()), emptyList())

    @AfterEach
    fun stopServers() {
        servers.forEach { server -> server.stop() }
    }

    @Test
    fun `answers the session`() {
        val port = startedServer()

        val response = get(port, "/api/session")

        assertEquals(200, response.statusCode())
        assertEquals("""{"app":"Sample","liveIntervalMs":1000,"liveInterval":"second"}""", response.body())
        assertEquals("application/json; charset=utf-8", response.headers().firstValue("Content-Type").orElse(""))
    }

    @Test
    fun `answers a captured snapshot with the security headers`() {
        source.nextCapture = sampleCapture
        val port = startedServer()

        val response = get(port, "/api/snapshot")

        assertTrue(response.body().startsWith("""{"state":"captured","app":"Sample (pid 4812)""""), response.body())
        assertTrue(""""durationMs":118,""" in response.body(), response.body())
        val expectedHeaders =
            listOf(
                "default-src 'none'; script-src 'self'; style-src 'self'; img-src data:; connect-src 'self'; " +
                    "base-uri 'none'; form-action 'none'; frame-ancestors 'none'",
                "nosniff",
                "no-referrer",
                "no-store",
            )
        val headerNames =
            listOf("Content-Security-Policy", "X-Content-Type-Options", "Referrer-Policy", "Cache-Control")
        assertEquals(expectedHeaders, headerNames.map { name -> response.headers().firstValue(name).orElse("") })
    }

    @Test
    fun `passes the window index to the source`() {
        source.nextCapture = sampleCapture
        val port = startedServer()

        get(port, "/api/snapshot?window=1")

        assertEquals(listOf(WindowSelector.ByIndex(1)), source.askedWindows)
    }

    @Test
    fun `uses the initial window when none is asked`() {
        source.nextCapture = sampleCapture
        val port = startedServer(InspectorSession("Sample", WindowSelector.ByTitle("Dialog")))

        get(port, "/api/snapshot")

        assertEquals(listOf(WindowSelector.ByTitle("Dialog")), source.askedWindows)
    }

    @Test
    fun `answers bad request for a window that is not an index`() {
        val port = startedServer()

        val response = get(port, "/api/snapshot?window=x")

        assertEquals(400, response.statusCode())
        assertEquals("""{"error":"window needs a window index such as 0, not \"x\"."}""", response.body())
        assertEquals(emptyList<WindowSelector?>(), source.askedWindows)
    }

    @Test
    fun `answers failed when the capture has no tree`() {
        source.nextCapture = sampleCapture.copy(screenshot = sampleScreenshot(tree = null))
        val port = startedServer()

        val response = get(port, "/api/snapshot")

        assertEquals("""{"state":"failed","message":"${ServerText.NO_TREE}"}""", response.body())
    }

    @Test
    fun `answers failed when the picture is not base64`() {
        source.nextCapture =
            sampleCapture.copy(screenshot = sampleScreenshot(sampleWindow()).copy(pngBase64 = "not a picture"))
        val port = startedServer()

        val response = get(port, "/api/snapshot")

        assertEquals("""{"state":"failed","message":"${ServerText.NOT_A_PICTURE}"}""", response.body())
    }

    @Test
    fun `answers failed when the source throws`() {
        source.failure = IllegalStateException("boom")
        val port = startedServer()

        val response = get(port, "/api/snapshot")

        val message =
            "The inspector hit an internal error (java.lang.IllegalStateException: boom). Refresh to try again."
        assertEquals("""{"state":"failed","message":"$message"}""", response.body())
        assertEquals(200, get(port, "/api/session").statusCode())
    }

    @Test
    fun `answers the window listing`() {
        val bounds = Bounds(x = 0.0, y = 0.0, width = 900.0, height = 400.0)
        source.listing =
            WindowListing.Listed(listOf(WindowInfo(0, "cdb sample", WindowKind.FRAME, bounds, 2.0, emptyList(), null)))
        val port = startedServer()

        val response = get(port, "/api/windows")

        assertEquals(
            """{"state":"listed","windows":[{"index":0,"title":"cdb sample","kind":"frame"}]}""",
            response.body(),
        )
    }

    @Test
    fun `refuses a foreign host over a raw socket`() {
        val port = startedServer()

        val answer = rawGet(port, "/api/session", host = "evil.example:$port")

        assertEquals(403, statusOf(answer))
        assertTrue(ServerText.foreignHost(port) in answer, answer)
    }

    @Test
    fun `answers not found for an unknown path`() {
        val port = startedServer()

        val response = get(port, "/x")

        assertEquals(404, response.statusCode())
        assertEquals("""{"error":"Nothing at /x. The inspector serves its page at /."}""", response.body())
    }

    @Test
    fun `answers method not allowed for post`() {
        val port = startedServer()
        val request = requestFor(port, "/api/session").POST(HttpRequest.BodyPublishers.ofString("{}")).build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofString())

        assertEquals(405, response.statusCode())
        assertEquals("GET", response.headers().firstValue("Allow").orElse(""))
    }

    @Test
    fun `sends no cross-origin header`() {
        source.nextCapture = sampleCapture
        val port = startedServer()
        val request = requestFor(port, "/api/snapshot").header("Origin", "http://evil.example").build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofString())

        val names =
            response
                .headers()
                .map()
                .keys
                .map { name -> name.lowercase() }
        assertFalse(names.any { name -> name.startsWith("access-control-") }, names.toString())
    }

    @Test
    fun `runs one capture at a time`() {
        val gate = CountDownLatch(1)
        val gatedSource = FakeSnapshotSource(gate).apply { nextCapture = sampleCapture }
        val port = startedServer(source = gatedSource)

        val first = client.sendAsync(withToken(port, "/api/snapshot"), HttpResponse.BodyHandlers.ofString())
        assertTrue(gatedSource.captureStarted.await(WAIT_SECONDS, TimeUnit.SECONDS))
        val second = client.sendAsync(withToken(port, "/api/snapshot"), HttpResponse.BodyHandlers.ofString())
        gate.countDown()
        listOf(first, second).forEach { response -> response.get(WAIT_SECONDS, TimeUnit.SECONDS) }

        assertEquals(listOf(CAPTURE_STARTED, CAPTURE_ENDED, CAPTURE_STARTED, CAPTURE_ENDED), gatedSource.events)
    }

    @Test
    fun `frees its port when closed`() {
        val port = startedServer()

        servers.removeAt(0).stop()

        assertThrows<ConnectException> {
            Socket().use { socket -> socket.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port)) }
        }
    }

    @Test
    fun `binds only the loopback address`() {
        val server = trackedServer(InspectorSession("Sample", null), source)

        server.start()

        assertTrue(server.boundAddress().isLoopbackAddress, server.boundAddress().toString())
    }

    @Test
    fun `prints the loopback address with its port and token`() {
        val started = startInspector(setupWith(source, InspectorSession("Sample", null))) as InspectorStart.Started

        started.inspector.use { inspector ->
            val address = URI(inspector.url)
            assertEquals("127.0.0.1", address.host)
            assertEquals(inspector.port, address.port)
            assertTrue(Regex("token=[A-Za-z0-9_-]{43}").matches(address.fragment), address.fragment)
        }
    }

    @Test
    fun `answers the api with the token in its address`() {
        val started = startInspector(setupWith(source, InspectorSession("Sample", null))) as InspectorStart.Started

        val status =
            started.inspector.use { inspector ->
                val token = URI(inspector.url).fragment.removePrefix("token=")
                val request = requestFor(inspector.port, "/api/session").header("X-Cdb-Token", token).build()
                client.send(request, HttpResponse.BodyHandlers.ofString()).statusCode()
            }

        assertEquals(200, status)
    }

    @Test
    fun `serves the page as html`() {
        val started = startInspector(setupWith(source, InspectorSession("Sample", null))) as InspectorStart.Started

        val response = started.inspector.use { inspector -> plainGet(inspector.port, "/") }

        assertEquals(200, response.statusCode())
        assertEquals("text/html; charset=utf-8", response.headers().firstValue("Content-Type").orElse(""))
        assertTrue(response.body().startsWith("<!doctype html>"), response.body())
        assertTrue(response.headers().firstValue("Content-Security-Policy").isPresent)
    }

    @Test
    fun `serves every stylesheet and script with its type and the security policy`() {
        val started = startInspector(setupWith(source, InspectorSession("Sample", null))) as InspectorStart.Started
        val expected =
            STYLESHEET_FILES.map { name -> "/$name" to "200 text/css; charset=utf-8 $CONTENT_SECURITY_POLICY" } +
                SCRIPT_FILES.map { name -> "/$name" to "200 text/javascript; charset=utf-8 $CONTENT_SECURITY_POLICY" }

        val answered =
            started.inspector.use { inspector ->
                expected.map { (path, _) -> path to statusTypeAndPolicy(plainGet(inspector.port, path)) }
            }

        assertEquals(expected, answered)
    }

    private fun statusTypeAndPolicy(response: HttpResponse<String>): String {
        val headers = response.headers()
        val type = headers.firstValue("Content-Type").orElse("")
        return "${response.statusCode()} $type ${headers.firstValue("Content-Security-Policy").orElse("")}"
    }

    private fun plainGet(
        port: Int,
        path: String,
    ): HttpResponse<String> = client.send(requestFor(port, path).build(), HttpResponse.BodyHandlers.ofString())

    private fun startedServer(
        session: InspectorSession = InspectorSession("Sample", null),
        source: FakeSnapshotSource = this.source,
    ): Int = trackedServer(session, source).start()

    private fun trackedServer(
        session: InspectorSession,
        source: FakeSnapshotSource,
    ): InspectorServer {
        val server = InspectorServer(setupWith(source, session), PageToken.of(TOKEN), PageFiles(emptyMap()))
        servers += server
        return server
    }

    private fun setupWith(
        source: FakeSnapshotSource,
        session: InspectorSession,
    ): InspectorSetup {
        val time = AtomicLong(0)
        return InspectorSetup(source, sampleWording, session, clock = { time.getAndAdd(CAPTURE_MS) })
    }

    private fun get(
        port: Int,
        path: String,
    ): HttpResponse<String> = client.send(withToken(port, path), HttpResponse.BodyHandlers.ofString())

    private fun withToken(
        port: Int,
        path: String,
    ): HttpRequest = requestFor(port, path).header("X-Cdb-Token", TOKEN).build()

    private fun requestFor(
        port: Int,
        path: String,
    ): HttpRequest.Builder = HttpRequest.newBuilder(URI("http://127.0.0.1:$port$path"))
}
