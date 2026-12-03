package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val ADDRESS = "http://127.0.0.1:53121/#token=abc"

class InspectPrinterTest {
    @Test
    fun `prints the address alone`() {
        assertEquals(ADDRESS, InspectPrinter.text(InspectedAddress(ADDRESS, 53121, samplePortFile(4812, "MyApp"))))
    }

    @Test
    fun `prints the address port app and pid as json`() {
        val json = InspectPrinter.json(InspectedAddress(ADDRESS, 53121, samplePortFile(4812, "MyApp")))

        assertEquals("""{"url":"$ADDRESS","port":53121,"app":"MyApp","pid":4812}""", json.toJsonText())
    }
}
