package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.inspector.Capture
import com.mitsinsar.cdb.inspector.FakeSnapshotSource
import com.mitsinsar.cdb.inspector.InspectorSession
import com.mitsinsar.cdb.inspector.WindowListing
import com.mitsinsar.cdb.inspector.sampleScreenshot
import com.mitsinsar.cdb.inspector.sampleWindow
import com.mitsinsar.cdb.protocol.request.WindowSelector
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.window.WindowInfo
import com.mitsinsar.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ApiRoutesTest {
    private val fixture = ServerFixture()
    private val source = FakeSnapshotSource()

    @AfterEach
    fun stopServers() {
        fixture.stopAll()
    }

    @Test
    fun `answers the session`() {
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/session")

        assertEquals(200, response.statusCode())
        assertEquals("""{"app":"Sample","liveIntervalMs":1000,"liveInterval":"second"}""", response.body())
        assertEquals("application/json; charset=utf-8", response.headers().firstValue("Content-Type").orElse(""))
    }

    @Test
    fun `answers a captured snapshot with the security headers`() {
        source.nextCapture = sampleCapture
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/snapshot")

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
        val port = fixture.start(source)

        fixture.get(port, "/api/snapshot?window=1")

        assertEquals(listOf(WindowSelector.ByIndex(1)), source.askedWindows)
    }

    @Test
    fun `uses the initial window when none is asked`() {
        source.nextCapture = sampleCapture
        val port = fixture.start(source, InspectorSession("Sample", WindowSelector.ByTitle("Dialog")))

        fixture.get(port, "/api/snapshot")

        assertEquals(listOf(WindowSelector.ByTitle("Dialog")), source.askedWindows)
    }

    @Test
    fun `answers bad request for a window that is not an index`() {
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/snapshot?window=x")

        assertEquals(400, response.statusCode())
        assertEquals("""{"error":"window needs a window index such as 0, not \"x\"."}""", response.body())
        assertEquals(emptyList<WindowSelector?>(), source.askedWindows)
    }

    @Test
    fun `answers bad request for a window with a broken escape`() {
        val port = fixture.start(source)

        val answer = rawRequest(RawRequest("GET", port, "/api/snapshot?window=%zz", "127.0.0.1:$port", TEST_TOKEN))

        assertEquals(400, statusOf(answer))
    }

    @Test
    fun `answers no window when the asked window is gone`() {
        source.nextCapture = Capture.NoWindow("No window 1 in Sample (pid 4812).")
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/snapshot?window=1")

        assertEquals("""{"state":"noWindow","message":"No window 1 in Sample (pid 4812)."}""", response.body())
    }

    @Test
    fun `answers failed when the capture has no tree`() {
        source.nextCapture = sampleCapture.copy(screenshot = sampleScreenshot(tree = null))
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/snapshot")

        assertEquals("""{"state":"failed","message":"${ServerText.NO_TREE}"}""", response.body())
    }

    @Test
    fun `answers failed when the picture is not base64`() {
        source.nextCapture =
            sampleCapture.copy(screenshot = sampleScreenshot(sampleWindow()).copy(pngBase64 = "not a picture"))
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/snapshot")

        assertEquals("""{"state":"failed","message":"${ServerText.NOT_A_PICTURE}"}""", response.body())
    }

    @Test
    fun `answers failed when the source throws`() {
        source.failure = IllegalStateException("boom")
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/snapshot")

        val message =
            "The inspector hit an internal error (java.lang.IllegalStateException: boom). Refresh to try again."
        assertEquals("""{"state":"failed","message":"$message"}""", response.body())
        assertEquals(200, fixture.get(port, "/api/session").statusCode())
    }

    @Test
    fun `answers the window listing`() {
        val bounds = Bounds(x = 0.0, y = 0.0, width = 900.0, height = 400.0)
        source.listing =
            WindowListing.Listed(listOf(WindowInfo(0, "cdb sample", WindowKind.FRAME, bounds, 2.0, emptyList(), null)))
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/windows")

        assertEquals(
            """{"state":"listed","windows":[{"index":0,"title":"cdb sample","kind":"frame"}]}""",
            response.body(),
        )
    }

    @Test
    fun `answers unavailable when listing the windows throws`() {
        source.listingFailure = IllegalStateException("boom")
        val port = fixture.start(source)

        val response = fixture.get(port, "/api/windows")

        val message =
            "The inspector hit an internal error (java.lang.IllegalStateException: boom). Refresh to try again."
        assertEquals(200, response.statusCode())
        assertEquals("""{"state":"unavailable","message":"$message"}""", response.body())
    }
}
