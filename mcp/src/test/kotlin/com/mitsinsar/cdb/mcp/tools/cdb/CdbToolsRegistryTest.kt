package com.mitsinsar.cdb.mcp.tools.cdb

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CdbToolsRegistryTest {
    @Test
    fun `fails to build when a parameter has no description`() {
        val tools = FakeCdbTools(parameterNames = describedParameters - "window")

        val error = assertThrows(IllegalStateException::class.java) { cdbToolRegistry(tools) }

        assertEquals("No description of \"window\" in dump", error.message)
    }
}
