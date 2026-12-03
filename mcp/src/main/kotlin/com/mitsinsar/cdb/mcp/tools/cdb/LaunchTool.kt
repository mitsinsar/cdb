package com.mitsinsar.cdb.mcp.tools.cdb

private val untilNames = LaunchUntil.entries.map { until -> until.wireName }

private val launchSchema =
    ToolSchema(
        ToolName.LAUNCH,
        listOf(
            stringProperty(ParameterName.JAR),
            stringProperty(ParameterName.CLASSPATH),
            stringProperty(ParameterName.MAIN),
            nonEmptyStringArrayProperty(ParameterName.COMMAND),
            stringProperty(ParameterName.BUNDLE),
            stringArrayProperty(ParameterName.ARGS),
            booleanProperty(ParameterName.GRADLE),
            stringProperty(ParameterName.TASK),
            stringArrayProperty(ParameterName.GRADLE_ARGS),
            stringArrayProperty(ParameterName.JVM_ARGS),
            stringMapProperty(ParameterName.ENV),
            stringProperty(ParameterName.CWD),
            stringProperty(ParameterName.NAME),
            stringProperty(ParameterName.DATA_DIR),
            choiceProperty(ParameterName.UNTIL, untilNames),
            durationProperty(ParameterName.TIMEOUT_MS),
            booleanProperty(ParameterName.KEEP_ON_FAILURE),
            booleanProperty(ParameterName.OWN_RUNTIME),
            booleanProperty(ParameterName.COPY),
        ) + environmentProperties,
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
            bundle = arguments.string(ParameterName.BUNDLE),
            args = arguments.stringList(ParameterName.ARGS).orEmpty(),
            gradle = arguments.flag(ParameterName.GRADLE),
            task = arguments.string(ParameterName.TASK),
            gradleArgs = arguments.stringList(ParameterName.GRADLE_ARGS).orEmpty(),
            jvmArgs = arguments.stringList(ParameterName.JVM_ARGS).orEmpty(),
            env = arguments.stringMap(ParameterName.ENV).orEmpty(),
            cwd = arguments.string(ParameterName.CWD),
            name = arguments.string(ParameterName.NAME),
            dataDir = arguments.string(ParameterName.DATA_DIR),
            until = readUntil(arguments),
            timeoutMs = arguments.duration(ParameterName.TIMEOUT_MS),
            keepOnFailure = arguments.flag(ParameterName.KEEP_ON_FAILURE),
            ownRuntime = arguments.flag(ParameterName.OWN_RUNTIME),
            copy = arguments.flag(ParameterName.COPY),
            locale = arguments.string(ParameterName.LOCALE),
            timeZone = arguments.string(ParameterName.TIME_ZONE),
            scale = arguments.scale(),
        )
    return arguments.requestOf(request)
}

private fun readUntil(arguments: ToolArguments): LaunchUntil? =
    arguments.read(ParameterName.UNTIL, ArgumentText.oneOf(untilNames)) { value ->
        LaunchUntil.entries.firstOrNull { until -> until.wireName == asString(value) }
    }
