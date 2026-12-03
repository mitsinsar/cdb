package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QuitPrinterTest {
    private val app = samplePortFile(pid = 4812L, name = "SampleAppKt")

    @Test
    fun `prints the quit line`() {
        assertEquals("SampleAppKt (pid 4812) quit.", QuitPrinter.text(QuitOutcome.Quit(app, closedWindows = 1)))
    }

    @Test
    fun `writes the windows it closed`() {
        val json = QuitPrinter.json(QuitOutcome.Quit(app, closedWindows = 1)).toJsonText()

        assertEquals("""{"name":"SampleAppKt","pid":4812,"closedWindows":1}""", json)
    }

    @Test
    fun `writes null windows when unknown`() {
        val json = QuitPrinter.json(QuitOutcome.Quit(app, closedWindows = null)).toJsonText()

        assertEquals("""{"name":"SampleAppKt","pid":4812,"closedWindows":null}""", json)
    }

    @Test
    fun `explains a still running app`() {
        val failure = QuitPrinter.stillRunning(QuitOutcome.StillRunning(app, 10_000L))

        val expected =
            "SampleAppKt (pid 4812) is still running 10s after its windows were asked to close. " +
                "It may be asking something, such as whether to save: run cdb dump -a 4812 to see. " +
                "cdb kill -a 4812 stops it."
        assertEquals(expected, failure.message)
    }
}
