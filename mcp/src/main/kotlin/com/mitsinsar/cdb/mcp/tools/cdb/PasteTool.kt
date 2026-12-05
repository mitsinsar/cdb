package com.mitsinsar.cdb.mcp.tools.cdb

private val pasteSchema =
    ToolSchema(
        ToolName.PASTE,
        listOf(
            appProperty,
            windowProperty,
            nonEmptyStringProperty(ParameterName.TEXT),
            stringProperty(ParameterName.INTO),
            stringProperty(ParameterName.INTO_TAG),
            containsProperty,
            indexProperty,
            roleProperty,
            regexProperty,
            markProperty(ParameterName.INTO_MARK),
            booleanProperty(ParameterName.NO_RESTORE),
            targetWaitProperty,
            noScrollProperty,
        ),
        required = listOf(ParameterName.TEXT),
    )

internal fun pasteTool(tools: CdbTools): CdbTool<PasteRequest> = CdbTool(pasteSchema, ::readPasteRequest, tools::paste)

private fun readPasteRequest(arguments: ToolArguments): ArgumentRead<PasteRequest> {
    val request =
        arguments.requiredNonEmptyString(ParameterName.TEXT).map { text ->
            PasteRequest(
                app = arguments.app(),
                window = arguments.window(),
                text = text,
                into = arguments.string(ParameterName.INTO),
                intoTag = arguments.string(ParameterName.INTO_TAG),
                contains = arguments.contains(),
                index = arguments.index(),
                role = arguments.role(),
                regex = arguments.regex(),
                intoMark = arguments.mark(ParameterName.INTO_MARK),
                noRestore = arguments.flag(ParameterName.NO_RESTORE),
                waitMs = arguments.targetWait(),
                noScroll = arguments.noScroll(),
            )
        }
    return arguments.checked(request)
}
