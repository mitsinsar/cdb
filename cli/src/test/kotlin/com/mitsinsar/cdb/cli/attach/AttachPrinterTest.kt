package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val APP_PID = 4812L

class AttachPrinterTest {
    private val portFile = samplePortFile(pid = APP_PID, name = "SampleAppKt")

    @Test
    fun `says the app is attached`() {
        val text = AttachPrinter.text(AttachResult.Attached(portFile))

        assertEquals("Attached to SampleAppKt (pid 4812).", text)
    }

    @Test
    fun `says the app already has the agent`() {
        val text = AttachPrinter.text(AttachResult.AlreadyAttached(portFile))

        assertEquals("SampleAppKt (pid 4812) already has the cdb agent.", text)
    }

    @Test
    fun `lists name, pid, agent version and whether it was already attached as json`() {
        val json = AttachPrinter.json(portFile, isAlreadyAttached = true).toJsonText()

        assertEquals("""{"name":"SampleAppKt","pid":4812,"agentVersion":"0.1.0","alreadyAttached":true}""", json)
    }
}
