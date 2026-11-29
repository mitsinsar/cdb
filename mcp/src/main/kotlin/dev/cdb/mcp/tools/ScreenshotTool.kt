package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

private val screenshotSchema = ToolSchema(ToolName.SCREENSHOT, listOf(appProperty, windowProperty))

internal fun screenshotTool(tools: CdbTools): CdbTool<ScreenshotRequest> =
    CdbTool(screenshotSchema, ::readScreenshotRequest, tools::screenshot)

private fun readScreenshotRequest(arguments: ToolArguments): ArgumentRead<ScreenshotRequest> =
    arguments.requestOf(ScreenshotRequest(arguments.app(), arguments.window()))
