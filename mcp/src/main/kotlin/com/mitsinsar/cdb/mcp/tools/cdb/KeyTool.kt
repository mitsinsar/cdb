package com.mitsinsar.cdb.mcp.tools.cdb

private val keySchema =
    ToolSchema(
        ToolName.KEY,
        listOf(
            appProperty,
            windowProperty,
            nonEmptyStringArrayProperty(ParameterName.KEYS),
            stringProperty(ParameterName.ON),
            stringProperty(ParameterName.ON_TAG),
            containsProperty,
            indexProperty,
            roleProperty,
            regexProperty,
            markProperty(ParameterName.ON_MARK),
            targetWaitProperty,
            noScrollProperty,
        ),
        required = listOf(ParameterName.KEYS),
    )

internal fun keyTool(tools: CdbTools): CdbTool<KeyRequest> =
    CdbTool(keySchema, { arguments -> readKeyRequest(arguments, tools::parseKeySpec) }, tools::key)

private fun readKeyRequest(
    arguments: ToolArguments,
    parseKeySpec: (String) -> KeySpecResult,
): ArgumentRead<KeyRequest> {
    val request =
        readKeys(arguments, parseKeySpec).map { keys ->
            KeyRequest(
                app = arguments.app(),
                window = arguments.window(),
                keys = keys,
                on = arguments.string(ParameterName.ON),
                onTag = arguments.string(ParameterName.ON_TAG),
                contains = arguments.contains(),
                index = arguments.index(),
                role = arguments.role(),
                regex = arguments.regex(),
                onMark = arguments.mark(ParameterName.ON_MARK),
                waitMs = arguments.targetWait(),
                noScroll = arguments.noScroll(),
            )
        }
    return arguments.checked(request)
}

private fun readKeys(
    arguments: ToolArguments,
    parseKeySpec: (String) -> KeySpecResult,
): ArgumentRead<List<RequestedKey>> =
    arguments
        .requiredStringList(ParameterName.KEYS)
        .refusedWhen(ArgumentText.NO_KEYS) { specs -> specs.isEmpty() }
        .flatMap { specs ->
            allRead(specs.mapIndexed { position, spec -> requestedKey(position, spec, parseKeySpec(spec)) })
        }

private fun requestedKey(
    position: Int,
    spec: String,
    parsed: KeySpecResult,
): ArgumentRead<RequestedKey> =
    when (parsed) {
        is KeySpecResult.Parsed -> ArgumentRead.Read(RequestedKey(spec, parsed.keyPress))
        is KeySpecResult.Invalid -> ArgumentRead.Invalid(ArgumentText.invalidKey(position, parsed.reason))
    }
