package dev.cdb.mcp.tools.cdb

import dev.cdb.mcp.tools.ToolRegistry

/**
 * Builds the registry of the nine cdb tools.
 *
 * Fails with [IllegalStateException] when [CdbTools.describe] leaves out a parameter's description.
 */
fun cdbToolRegistry(tools: CdbTools): ToolRegistry =
    ToolRegistry(
        listOf(
            devicesTool(tools).toDefinition(tools),
            launchTool(tools).toDefinition(tools),
            killTool(tools).toDefinition(tools),
            dumpTool(tools).toDefinition(tools),
            tapTool(tools).toDefinition(tools),
            typeTool(tools).toDefinition(tools),
            keyTool(tools).toDefinition(tools),
            waitTool(tools).toDefinition(tools),
            screenshotTool(tools).toDefinition(tools),
        ),
    )
