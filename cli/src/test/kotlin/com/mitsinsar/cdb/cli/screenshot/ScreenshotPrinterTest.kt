package com.mitsinsar.cdb.cli.screenshot

import com.mitsinsar.cdb.cli.jsonTextOf
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.response.CaptureMethod
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class ScreenshotPrinterTest {
    @Test
    fun `prints the path, size, scale and method as json without the image`() {
        val result = CommandResult.ScreenshotResult("aGVsbG8=", 1600, 1200, 2.0, CaptureMethod.SCREEN_CAPTURE)

        val path = Path.of("/tmp/shot.png")
        val json = savedScreenshotJson(path, result).toJsonText()

        val expected = """{"path":${jsonTextOf(path)},"width":1600,"height":1200,"scale":2,"method":"screen_capture"}"""
        assertEquals(expected, json)
    }
}
