package dev.cdb.inspector.server

import dev.cdb.inspector.Capture
import dev.cdb.inspector.FakeSnapshotSource
import dev.cdb.inspector.InspectorSession
import dev.cdb.inspector.InspectorSetup
import dev.cdb.inspector.sampleScreenshot
import dev.cdb.inspector.sampleWindow
import dev.cdb.inspector.sampleWording
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.atomic.AtomicLong

const val TEST_TOKEN = "known-token"
private const val CAPTURE_MS = 118L

val sampleSession = InspectorSession("Sample", null)
val sampleCapture = Capture.Taken("Sample (pid 4812)", sampleScreenshot(sampleWindow()), emptyList())

internal class ServerFixture {
    val client: HttpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
    private val servers = mutableListOf<InspectorServer>()

    fun start(
        source: FakeSnapshotSource,
        session: InspectorSession = sampleSession,
    ): Int = server(source, session).start()

    fun server(
        source: FakeSnapshotSource,
        session: InspectorSession = sampleSession,
    ): InspectorServer {
        val server = InspectorServer(setupWith(source, session), PageToken.of(TEST_TOKEN), PageFiles(emptyMap()))
        servers += server
        return server
    }

    fun stopAll() {
        servers.forEach { server -> server.stop() }
        servers.clear()
    }

    fun get(
        port: Int,
        path: String,
    ): HttpResponse<String> = client.send(withToken(port, path), HttpResponse.BodyHandlers.ofString())

    fun plainGet(
        port: Int,
        path: String,
    ): HttpResponse<String> = client.send(requestFor(port, path).build(), HttpResponse.BodyHandlers.ofString())

    fun withToken(
        port: Int,
        path: String,
    ): HttpRequest = requestFor(port, path).header(TOKEN_HEADER, TEST_TOKEN).build()

    fun requestFor(
        port: Int,
        path: String,
    ): HttpRequest.Builder = HttpRequest.newBuilder(URI("http://127.0.0.1:$port$path"))
}

internal fun setupWith(
    source: FakeSnapshotSource,
    session: InspectorSession = sampleSession,
): InspectorSetup {
    val time = AtomicLong(0)
    return InspectorSetup(source, sampleWording, session, clock = { time.getAndAdd(CAPTURE_MS) })
}
