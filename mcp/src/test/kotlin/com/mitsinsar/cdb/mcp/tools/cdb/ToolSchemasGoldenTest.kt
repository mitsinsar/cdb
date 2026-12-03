package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.tools.toListedJson
import com.mitsinsar.cdb.protocol.json.JsonParseResult
import com.mitsinsar.cdb.protocol.json.JsonValue
import com.mitsinsar.cdb.protocol.json.parseJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

class ToolSchemasGoldenTest {
    private val registry = cdbToolRegistry(FakeCdbTools())

    @Test
    fun `lists the cdb tools in order`() {
        val names = registry.definitions.map { definition -> definition.name }

        assertEquals(CDB_TOOL_NAMES, names)
    }

    @ParameterizedTest
    @MethodSource("toolNames")
    fun `lists every tool with its schema`(tool: String) {
        val listed = registry.find(tool)?.toListedJson()

        assertEquals(golden(tool), listed)
    }

    private fun golden(tool: String): JsonValue {
        val resource = javaClass.getResource("/tool-schemas/$tool.json") ?: error("No golden schema for $tool")
        return (parseJson(resource.readText()) as JsonParseResult.Parsed).value
    }

    companion object {
        @JvmStatic
        fun toolNames(): List<String> = CDB_TOOL_NAMES
    }
}
