package com.mitsinsar.cdb.mcp.tools

class ToolRegistry(
    val definitions: List<ToolDefinition>,
) {
    private val byName = definitions.associateBy { definition -> definition.name }

    fun find(name: String): ToolDefinition? = byName[name]
}
