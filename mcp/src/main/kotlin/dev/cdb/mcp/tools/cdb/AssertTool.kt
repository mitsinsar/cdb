package dev.cdb.mcp.tools.cdb

private val assertSchema =
    ToolSchema(ToolName.ASSERT, elementProperties + booleanProperty(ParameterName.GONE) + checkProperties)

internal fun assertTool(tools: CdbTools): CdbTool<AssertRequest> =
    CdbTool(assertSchema, ::readAssertRequest, tools::assert)

private fun readAssertRequest(arguments: ToolArguments): ArgumentRead<AssertRequest> {
    val request =
        AssertRequest(
            app = arguments.app(),
            window = arguments.window(),
            text = arguments.string(ParameterName.TEXT),
            tag = arguments.string(ParameterName.TAG),
            contains = arguments.contains(),
            index = arguments.index(),
            role = arguments.role(),
            regex = arguments.regex(),
            isGone = arguments.flag(ParameterName.GONE),
            check = arguments.checks(),
        )
    return arguments.requestOf(request)
}
