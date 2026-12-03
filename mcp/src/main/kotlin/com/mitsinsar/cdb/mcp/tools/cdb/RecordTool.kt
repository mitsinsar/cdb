package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.protocol.json.JsonValue

private const val LOWEST_RATE = 1L

private val actionNames = RecordAction.entries.map { action -> action.wireName }

private val recordSchema =
    ToolSchema(
        ToolName.RECORD,
        listOf(
            choiceProperty(ParameterName.ACTION, actionNames),
            appProperty,
            windowProperty,
            stringProperty(ParameterName.OUTPUT),
            stringProperty(ParameterName.FRAMES),
            integerProperty(ParameterName.FPS, LOWEST_RATE),
            integerProperty(ParameterName.TIMEOUT_MS, LOWEST_RATE),
        ),
        required = listOf(ParameterName.ACTION),
    )

internal fun recordTool(tools: CdbTools): CdbTool<RecordRequest> =
    CdbTool(recordSchema, ::readRecordRequest, tools::record)

private fun readRecordRequest(arguments: ToolArguments): ArgumentRead<RecordRequest> {
    val settings =
        RecordRequest(
            action = RecordAction.START,
            app = arguments.app(),
            window = arguments.window(),
            output = arguments.string(ParameterName.OUTPUT),
            frames = arguments.string(ParameterName.FRAMES),
            fps = arguments.int(ParameterName.FPS, LOWEST_RATE.toInt()),
            timeoutMs = arguments.long(ParameterName.TIMEOUT_MS, LOWEST_RATE),
        )
    val action = arguments.requiredValue(ParameterName.ACTION, ArgumentText.oneOf(actionNames), ::asAction)
    return arguments.checked(action.flatMap { chosen -> recordRequestOf(chosen, settings) })
}

private fun asAction(value: JsonValue): RecordAction? =
    RecordAction.entries.firstOrNull { action -> action.wireName == asString(value) }

private fun recordRequestOf(
    action: RecordAction,
    settings: RecordRequest,
): ArgumentRead<RecordRequest> {
    val misplaced = startSettingsOf(settings)
    if (action == RecordAction.STOP && misplaced.isNotEmpty()) {
        return ArgumentRead.Invalid(ArgumentText.onlyWith(misplaced, RecordAction.START.wireName))
    }
    return ArgumentRead.Read(settings.copy(action = action))
}

private fun startSettingsOf(settings: RecordRequest): List<String> =
    listOfNotNull(
        ParameterName.APP.takeIf { settings.app != null },
        ParameterName.WINDOW.takeIf { settings.window != null },
        ParameterName.OUTPUT.takeIf { settings.output != null },
        ParameterName.FRAMES.takeIf { settings.frames != null },
        ParameterName.FPS.takeIf { settings.fps != null },
        ParameterName.TIMEOUT_MS.takeIf { settings.timeoutMs != null },
    )
