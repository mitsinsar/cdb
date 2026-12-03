package com.mitsinsar.cdb.cli.devices

import com.mitsinsar.cdb.cli.discovery.AppInfo
import com.mitsinsar.cdb.cli.discovery.LiveApp
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DevicesPrinterTest {
    private val notes = LiveApp(samplePortFile(pid = 101, name = "Notes"), AppInfo.Known("0.1.0", windowCount = 2))
    private val calendar =
        LiveApp(samplePortFile(pid = 20_202, name = "Calendar"), AppInfo.Known("0.1.0", windowCount = 10))

    @Test
    fun `aligns devices into columns`() {
        val text = DevicesPrinter.text(listOf(notes, calendar))

        val expected =
            "Notes     pid 101    2 windows   v0.1.0\n" +
                "Calendar  pid 20202  10 windows  v0.1.0"
        assertEquals(expected, text)
    }

    @Test
    fun `shows the port file version and an unknown window count when the app did not answer`() {
        val silent = LiveApp(samplePortFile(pid = 7, name = "Silent"), AppInfo.Unknown)

        val text = DevicesPrinter.text(listOf(silent))

        assertEquals("Silent  pid 7  ? windows  v0.1.0", text)
    }

    @Test
    fun `says window in the singular for one window`() {
        val single = LiveApp(samplePortFile(pid = 7, name = "Single"), AppInfo.Known("0.1.0", windowCount = 1))

        val text = DevicesPrinter.text(listOf(single))

        assertEquals("Single  pid 7  1 window  v0.1.0", text)
    }

    @Test
    fun `prints nothing for an empty list`() {
        assertEquals("", DevicesPrinter.text(emptyList()))
        assertEquals("[]", DevicesPrinter.json(emptyList()).toJsonText())
    }

    @Test
    fun `lists devices as a json array`() {
        val json = DevicesPrinter.json(listOf(notes, calendar)).toJsonText()

        val expected =
            """[{"name":"Notes","pid":101,"windowCount":2,"agentVersion":"0.1.0"},""" +
                """{"name":"Calendar","pid":20202,"windowCount":10,"agentVersion":"0.1.0"}]"""
        assertEquals(expected, json)
    }

    @Test
    fun `lists a null window count in json when the app did not answer`() {
        val silent = LiveApp(samplePortFile(pid = 7, name = "Silent"), AppInfo.Unknown)

        val json = DevicesPrinter.json(listOf(silent)).toJsonText()

        assertEquals("""[{"name":"Silent","pid":7,"windowCount":null,"agentVersion":"0.1.0"}]""", json)
    }
}
