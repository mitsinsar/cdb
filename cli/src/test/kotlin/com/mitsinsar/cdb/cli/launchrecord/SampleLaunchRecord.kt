package com.mitsinsar.cdb.cli.launchrecord

internal fun sampleArguments(
    jar: String? = "build/app.jar",
    envKeys: List<String> = emptyList(),
): RecordedArguments =
    RecordedArguments(
        jar = jar,
        classpath = null,
        main = null,
        args = emptyList(),
        java = null,
        command = emptyList(),
        jvmArgs = emptyList(),
        envKeys = envKeys,
        unsetEnv = emptyList(),
        cwd = null,
        givenName = null,
        dataDir = null,
        agent = null,
        inject = null,
        until = "window",
        log = null,
        locale = null,
        timeZone = null,
        scale = null,
        gradle = false,
        task = null,
        gradleArgs = emptyList(),
        bundle = null,
        ownRuntime = false,
        copy = false,
    )

internal fun sampleRecord(
    launchId: String = "launch-1",
    name: String = "SampleAppKt",
    pid: Long = 4812L,
): LaunchRecord =
    LaunchRecord(
        launchId = launchId,
        name = name,
        pid = pid,
        startedAt = "2026-12-01T10:42:00Z",
        workingDirectory = "/home/me/app",
        logFile = "/home/me/.cdb/logs/$launchId.log",
        launch = sampleArguments(),
    )
