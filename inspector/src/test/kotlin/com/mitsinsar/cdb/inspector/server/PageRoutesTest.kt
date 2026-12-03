package com.mitsinsar.cdb.inspector.server

import com.mitsinsar.cdb.inspector.FakeSnapshotSource
import com.mitsinsar.cdb.inspector.InspectorStart
import com.mitsinsar.cdb.inspector.startInspector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.http.HttpResponse

class PageRoutesTest {
    private val fixture = ServerFixture()
    private val source = FakeSnapshotSource()

    @Test
    fun `serves the page as html`() {
        val started = startInspector(setupWith(source)) as InspectorStart.Started

        val response = started.inspector.use { inspector -> fixture.plainGet(inspector.port, "/") }

        assertEquals(200, response.statusCode())
        assertEquals("text/html; charset=utf-8", response.headers().firstValue("Content-Type").orElse(""))
        assertTrue(response.body().startsWith("<!doctype html>"), response.body())
        assertTrue(response.headers().firstValue("Content-Security-Policy").isPresent)
    }

    @Test
    fun `serves every stylesheet and script with its type and the security policy`() {
        val started = startInspector(setupWith(source)) as InspectorStart.Started
        val expected =
            STYLESHEET_FILES.map { name -> "/$name" to "200 text/css; charset=utf-8 $CONTENT_SECURITY_POLICY" } +
                SCRIPT_FILES.map { name -> "/$name" to "200 text/javascript; charset=utf-8 $CONTENT_SECURITY_POLICY" }

        val answered =
            started.inspector.use { inspector ->
                expected.map { (path, _) -> path to statusTypeAndPolicy(fixture.plainGet(inspector.port, path)) }
            }

        assertEquals(expected, answered)
    }

    private fun statusTypeAndPolicy(response: HttpResponse<String>): String {
        val headers = response.headers()
        val type = headers.firstValue("Content-Type").orElse("")
        return "${response.statusCode()} $type ${headers.firstValue("Content-Security-Policy").orElse("")}"
    }
}
