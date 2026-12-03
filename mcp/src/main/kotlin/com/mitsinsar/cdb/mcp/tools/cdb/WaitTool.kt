package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.request.SHORTEST_WAIT_POLL_MS

private val waitSchema =
    ToolSchema(
        ToolName.WAIT,
        elementProperties +
            listOf(
                markProperty(ParameterName.MARK),
                booleanProperty(ParameterName.GONE),
                booleanProperty(ParameterName.CHANGES),
                booleanProperty(ParameterName.IDLE),
                durationProperty(ParameterName.TIMEOUT_MS),
                integerProperty(ParameterName.POLL_MS, SHORTEST_WAIT_POLL_MS),
                durationProperty(ParameterName.QUIET_FOR_MS),
            ) + checkProperties,
    )

internal fun waitTool(tools: CdbTools): CdbTool<WaitRequest> = CdbTool(waitSchema, ::readWaitRequest, tools::wait)

private fun readWaitRequest(arguments: ToolArguments): ArgumentRead<WaitRequest> {
    val request =
        WaitRequest(
            app = arguments.app(),
            window = arguments.window(),
            text = arguments.string(ParameterName.TEXT),
            tag = arguments.string(ParameterName.TAG),
            contains = arguments.contains(),
            index = arguments.index(),
            role = arguments.role(),
            regex = arguments.regex(),
            gone = arguments.flag(ParameterName.GONE),
            changes = arguments.flag(ParameterName.CHANGES),
            idle = arguments.flag(ParameterName.IDLE),
            check = arguments.checks(),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            pollMs = arguments.long(ParameterName.POLL_MS, SHORTEST_WAIT_POLL_MS),
            quietForMs = arguments.duration(ParameterName.QUIET_FOR_MS),
            mark = arguments.mark(ParameterName.MARK),
        )
    return arguments.requestOf(request)
}
