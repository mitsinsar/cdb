package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools
import dev.cdb.protocol.request.SHORTEST_WAIT_POLL_MS

private val waitSchema =
    ToolSchema(
        ToolName.WAIT,
        listOf(
            appProperty,
            windowProperty,
            stringProperty(ParameterName.TEXT),
            stringProperty(ParameterName.TAG),
            containsProperty,
            indexProperty,
            booleanProperty(ParameterName.GONE),
            booleanProperty(ParameterName.CHANGES),
            booleanProperty(ParameterName.IDLE),
            durationProperty(ParameterName.TIMEOUT_MS),
            integerProperty(ParameterName.POLL_MS, SHORTEST_WAIT_POLL_MS),
            durationProperty(ParameterName.QUIET_FOR_MS),
        ),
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
            gone = arguments.flag(ParameterName.GONE),
            changes = arguments.flag(ParameterName.CHANGES),
            idle = arguments.flag(ParameterName.IDLE),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            pollMs = arguments.long(ParameterName.POLL_MS, SHORTEST_WAIT_POLL_MS),
            quietForMs = arguments.duration(ParameterName.QUIET_FOR_MS),
        )
    return arguments.requestOf(request, ::waitProblem)
}

private fun waitProblem(request: WaitRequest): String? {
    val givenConditionCount = listOf(request.gone, request.changes, request.idle).count { isGiven -> isGiven }
    if (givenConditionCount > 1) {
        return ArgumentText.atMostOne(listOf(ParameterName.GONE, ParameterName.CHANGES, ParameterName.IDLE))
    }
    if (request.idle) return idleProblem(request)
    return elementProblem(request)
}

private fun idleProblem(request: WaitRequest): String? {
    val hasSelector = request.text != null || request.tag != null || request.contains || request.index != null
    return ArgumentText.IDLE_TAKES_NO_SELECTOR.takeIf { hasSelector }
}

private fun elementProblem(request: WaitRequest): String? {
    if (listOfNotNull(request.text, request.tag).size != 1) return ArgumentText.WAIT_NEEDS_ONE_TARGET
    if (request.contains && request.text == null) return ArgumentText.containsNeedsText(ParameterName.TEXT)
    if (request.gone && request.index != null) return ArgumentText.GONE_TAKES_NO_INDEX
    return null
}
