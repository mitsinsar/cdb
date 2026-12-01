package dev.cdb.mcp.tools.cdb

private val screenshotSchema =
    ToolSchema(ToolName.SCREENSHOT, listOf(appProperty, windowProperty, booleanProperty(ParameterName.MARKS)))

internal fun screenshotTool(tools: CdbTools): CdbTool<ScreenshotRequest> =
    CdbTool(screenshotSchema, ::readScreenshotRequest, tools::screenshot)

private fun readScreenshotRequest(arguments: ToolArguments): ArgumentRead<ScreenshotRequest> =
    arguments.requestOf(ScreenshotRequest(arguments.app(), arguments.window(), arguments.flag(ParameterName.MARKS)))
