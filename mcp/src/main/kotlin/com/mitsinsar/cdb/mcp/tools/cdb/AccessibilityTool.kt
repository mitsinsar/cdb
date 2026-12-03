package com.mitsinsar.cdb.mcp.tools.cdb

private val accessibilitySchema = ToolSchema(ToolName.ACCESSIBILITY, listOf(appProperty, windowProperty))

internal fun accessibilityTool(tools: CdbTools): CdbTool<AccessibilityRequest> =
    CdbTool(
        accessibilitySchema,
        { arguments -> arguments.requestOf(AccessibilityRequest(arguments.app(), arguments.window())) },
        tools::accessibility,
    )
