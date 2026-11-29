package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.tools.toListedJson
import dev.cdb.protocol.json.JsonParseResult
import dev.cdb.protocol.json.JsonValue
import dev.cdb.protocol.json.parseJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class ToolSchemasGoldenTest {
    private val registry = cdbToolRegistry(FakeCdbTools())

    @Test
    fun `lists the cdb tools in order`() {
        val names = registry.definitions.map { definition -> definition.name }

        assertEquals(listOf("devices", "launch", "kill", "dump", "tap", "type", "key", "wait", "screenshot"), names)
    }

    @ParameterizedTest
    @ValueSource(strings = ["devices", "launch", "kill", "dump", "tap", "type", "key", "wait", "screenshot"])
    fun `lists every tool with its schema`(tool: String) {
        val listed = registry.find(tool)?.toListedJson()

        assertEquals(golden(tool), listed)
    }

    private fun golden(tool: String): JsonValue {
        val resource = javaClass.getResource("/tool-schemas/$tool.json") ?: error("No golden schema for $tool")
        return (parseJson(resource.readText()) as JsonParseResult.Parsed).value
    }
}
