package dev.cdb.mcp.tools

import dev.cdb.mcp.CdbTools

private val untilNames = LaunchUntil.entries.map { until -> until.wireName }

private val launchSchema =
    ToolSchema(
        ToolName.LAUNCH,
        listOf(
            stringProperty(ParameterName.JAR),
            stringProperty(ParameterName.CLASSPATH),
            stringProperty(ParameterName.MAIN),
            nonEmptyStringArrayProperty(ParameterName.COMMAND),
            stringArrayProperty(ParameterName.ARGS),
            stringArrayProperty(ParameterName.JVM_ARGS),
            stringMapProperty(ParameterName.ENV),
            stringProperty(ParameterName.CWD),
            stringProperty(ParameterName.NAME),
            stringProperty(ParameterName.DATA_DIR),
            choiceProperty(ParameterName.UNTIL, untilNames),
            durationProperty(ParameterName.TIMEOUT_MS),
            booleanProperty(ParameterName.KEEP_ON_FAILURE),
        ),
    )

internal fun launchTool(tools: CdbTools): CdbTool<LaunchRequest> =
    CdbTool(launchSchema, ::readLaunchRequest, tools::launch)

private fun readLaunchRequest(arguments: ToolArguments): ArgumentRead<LaunchRequest> {
    val request =
        LaunchRequest(
            jar = arguments.string(ParameterName.JAR),
            classpath = arguments.string(ParameterName.CLASSPATH),
            main = arguments.string(ParameterName.MAIN),
            command = arguments.stringList(ParameterName.COMMAND).orEmpty(),
            args = arguments.stringList(ParameterName.ARGS).orEmpty(),
            jvmArgs = arguments.stringList(ParameterName.JVM_ARGS).orEmpty(),
            env = arguments.stringMap(ParameterName.ENV).orEmpty(),
            cwd = arguments.string(ParameterName.CWD),
            name = arguments.string(ParameterName.NAME),
            dataDir = arguments.string(ParameterName.DATA_DIR),
            until = readUntil(arguments),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            keepOnFailure = arguments.flag(ParameterName.KEEP_ON_FAILURE),
        )
    return arguments.requestOf(request, ::launchProblem)
}

private fun readUntil(arguments: ToolArguments): LaunchUntil? =
    arguments.read(ParameterName.UNTIL, ArgumentText.oneOf(untilNames)) { value ->
        LaunchUntil.entries.firstOrNull { until -> until.wireName == asString(value) }
    }

private fun launchProblem(request: LaunchRequest): String? {
    val isMainClassGiven = request.classpath != null || request.main != null
    val givenFormCount =
        listOf(request.jar != null, isMainClassGiven, request.command.isNotEmpty()).count { isGiven -> isGiven }
    if (givenFormCount != 1) return ArgumentText.LAUNCH_NEEDS_ONE_TARGET
    if (isMainClassGiven && (request.classpath == null || request.main == null)) return ArgumentText.CLASSPATH_WITH_MAIN
    if (request.command.isNotEmpty() && request.args.isNotEmpty()) return ArgumentText.ARGS_NEED_JAR_OR_MAIN
    return null
}
