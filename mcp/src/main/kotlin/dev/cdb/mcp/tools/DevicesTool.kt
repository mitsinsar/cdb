package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

private val devicesSchema = ToolSchema(ToolName.DEVICES, properties = emptyList())

internal fun devicesTool(tools: CdbTools): CdbTool<Unit> =
    CdbTool(devicesSchema, { arguments -> arguments.requestOf(Unit) }, { _ -> tools.devices() })
