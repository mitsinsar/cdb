package com.mitsinsar.cdb.mcp.tools.cdb

private val findSchema =
    ToolSchema(
        ToolName.FIND,
        elementProperties +
            listOf(
                pointProperty(ParameterName.AT),
                markProperty(ParameterName.MARK),
                booleanProperty(ParameterName.VALUES_ONLY),
            ),
    )

internal fun findTool(tools: CdbTools): CdbTool<FindRequest> = CdbTool(findSchema, ::readFindRequest, tools::find)

private fun readFindRequest(arguments: ToolArguments): ArgumentRead<FindRequest> {
    val request =
        FindRequest(
            app = arguments.app(),
            window = arguments.window(),
            text = arguments.string(ParameterName.TEXT),
            tag = arguments.string(ParameterName.TAG),
            contains = arguments.contains(),
            index = arguments.index(),
            role = arguments.role(),
            regex = arguments.regex(),
            valuesOnly = arguments.flag(ParameterName.VALUES_ONLY),
            at = arguments.point(ParameterName.AT),
            mark = arguments.mark(ParameterName.MARK),
        )
    return arguments.requestOf(request)
}
