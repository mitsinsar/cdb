package com.mitsinsar.cdb.cli.record

import com.mitsinsar.cdb.cli.jsonTextOf
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class RecordPrinterTest {
    private val path = Path.of("/abs/demo.gif")

    @Test
    fun `says frames duration and rate`() {
        val text = recordedText(recordedWith(StopReason.TIMEOUT))

        assertEquals("$path: 84 frames over 9.6s (8.8 a second).", text)
    }

    @Test
    fun `writes every json field`() {
        val json = recordedJson(recordedWith(StopReason.TIMEOUT)).toJsonText()

        val expected =
            """{"path":${jsonTextOf(path)},"format":"gif","frames":84,"durationMs":9600,"width":900,"height":400,""" +
                """"scale":2,"stoppedBy":"timeout","failedFrames":0}"""
        assertEquals(expected, json)
    }

    @Test
    fun `writes the stop reason names`() {
        val names = StopReason.entries.map { reason -> recordedJson(recordedWith(reason)).fields["stoppedBy"] }

        val expected = listOf("timeout", "signal", "windowGone", "appGone").map(::JsonString)
        assertEquals(expected, names)
    }

    private fun recordedWith(reason: StopReason): Recorded =
        Recorded(path, RecordOutput.Gif(path), RecordSummary(84, 9_600, reason, 2.0), 900, 400)
}
