package dev.cdb.cli.screenshot

import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.response.CaptureMethod
import dev.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class ScreenshotPrinterTest {
    @Test
    fun `prints the path, size, scale and method as json without the image`() {
        val result = CommandResult.ScreenshotResult("aGVsbG8=", 1600, 1200, 2.0, CaptureMethod.SCREEN_CAPTURE)

        val json = savedScreenshotJson(Path.of("/tmp/shot.png"), result).toJsonText()

        val expected = """{"path":"/tmp/shot.png","width":1600,"height":1200,"scale":2,"method":"screen_capture"}"""
        assertEquals(expected, json)
    }
}
