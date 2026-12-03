package com.mitsinsar.cdb.mcp.tools.cdb

private val windowsSchema = ToolSchema(ToolName.WINDOWS, listOf(appProperty))

internal fun windowsTool(tools: CdbTools): CdbTool<WindowsRequest> =
    CdbTool(
        windowsSchema,
        { arguments -> arguments.requestOf(WindowsRequest(arguments.app())) },
        tools::windows,
    )
