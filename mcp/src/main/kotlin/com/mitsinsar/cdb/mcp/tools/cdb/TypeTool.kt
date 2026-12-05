package com.mitsinsar.cdb.mcp.tools.cdb

private val typeSchema =
    ToolSchema(
        ToolName.TYPE,
        listOf(
            appProperty,
            windowProperty,
            stringProperty(ParameterName.TEXT),
            stringProperty(ParameterName.INTO),
            stringProperty(ParameterName.INTO_TAG),
            containsProperty,
            indexProperty,
            roleProperty,
            regexProperty,
            markProperty(ParameterName.INTO_MARK),
            booleanProperty(ParameterName.CLEAR),
            targetWaitProperty,
            noScrollProperty,
        ),
        required = listOf(ParameterName.TEXT),
    )

internal fun typeTool(tools: CdbTools): CdbTool<TypeRequest> = CdbTool(typeSchema, ::readTypeRequest, tools::type)

private fun readTypeRequest(arguments: ToolArguments): ArgumentRead<TypeRequest> {
    val isClear = arguments.flag(ParameterName.CLEAR)
    val request =
        arguments
            .requiredValue(ParameterName.TEXT, ArgumentText.A_STRING, ::asString)
            .refusedWhen(ArgumentText.EMPTY_TEXT_WITHOUT_CLEAR) { text -> text.isEmpty() && !isClear }
            .map { text ->
                TypeRequest(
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
                    clear = isClear,
                    waitMs = arguments.targetWait(),
                    noScroll = arguments.noScroll(),
                )
            }
    return arguments.checked(request)
}
