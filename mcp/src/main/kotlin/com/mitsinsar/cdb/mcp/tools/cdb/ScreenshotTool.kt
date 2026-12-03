package com.mitsinsar.cdb.mcp.tools.cdb

private val screenshotSchema =
    ToolSchema(
        ToolName.SCREENSHOT,
        listOf(appProperty, windowProperty, booleanProperty(ParameterName.MARKS)) +
            (elementProperties - listOf(appProperty, windowProperty)) +
            listOf(markProperty(ParameterName.MARK), booleanProperty(ParameterName.ALL_WINDOWS)) +
            stringProperty(ParameterName.OUTPUT) +
            compareProperties,
    )

internal fun screenshotTool(tools: CdbTools): CdbTool<ScreenshotRequest> =
    CdbTool(screenshotSchema, ::readScreenshotRequest, tools::screenshot)

private fun readScreenshotRequest(arguments: ToolArguments): ArgumentRead<ScreenshotRequest> {
    val request =
        ScreenshotRequest(
            app = arguments.app(),
            window = arguments.window(),
            marks = arguments.flag(ParameterName.MARKS),
            text = arguments.string(ParameterName.TEXT),
            tag = arguments.string(ParameterName.TAG),
            contains = arguments.contains(),
            index = arguments.index(),
            role = arguments.role(),
            regex = arguments.regex(),
            mark = arguments.mark(ParameterName.MARK),
            allWindows = arguments.flag(ParameterName.ALL_WINDOWS),
            output = arguments.string(ParameterName.OUTPUT),
            compare = arguments.compareArguments(),
        )
    return arguments.requestOf(request)
}
