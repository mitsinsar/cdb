package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.request.LOGS_MAX_LIMIT
import com.mitsinsar.cdb.protocol.response.LogLevel

private const val LOWEST_LIMIT = 1
private const val FIRST_SEQUENCE_NUMBER = 0L
private val levelNames = (LogLevel.entries - LogLevel.UNKNOWN).map { level -> level.wireName() }

private val logsSchema =
    ToolSchema(
        ToolName.LOGS,
        listOf(
            appProperty,
            choiceProperty(ParameterName.LEVEL, levelNames),
            stringProperty(ParameterName.GREP),
            booleanProperty(ParameterName.REGEX),
            booleanProperty(ParameterName.UNCAUGHT),
            stepsProperty(ParameterName.LIMIT, LOWEST_LIMIT..LOGS_MAX_LIMIT),
            integerProperty(ParameterName.AFTER, FIRST_SEQUENCE_NUMBER),
        ),
    )

internal fun logsTool(tools: CdbTools): CdbTool<LogsRequest> = CdbTool(logsSchema, ::readLogsRequest, tools::logs)

private fun readLogsRequest(arguments: ToolArguments): ArgumentRead<LogsRequest> {
    val request =
        LogsRequest(
            app = arguments.app(),
            level = readLevel(arguments),
            grep = arguments.string(ParameterName.GREP),
            regex = arguments.flag(ParameterName.REGEX),
            uncaught = arguments.flag(ParameterName.UNCAUGHT),
            limit = arguments.steps(ParameterName.LIMIT, LOWEST_LIMIT..LOGS_MAX_LIMIT),
            after = arguments.long(ParameterName.AFTER, FIRST_SEQUENCE_NUMBER),
        )
    return arguments.requestOf(request)
}

private fun readLevel(arguments: ToolArguments): String? =
    arguments.read(ParameterName.LEVEL, ArgumentText.oneOf(levelNames)) { value ->
        asString(value)?.takeIf { name -> name in levelNames }
    }
