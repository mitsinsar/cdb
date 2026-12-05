package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.cli.attach.LaunchAttach
import com.mitsinsar.cdb.cli.attach.jvmAttachForThisRuntime
import com.mitsinsar.cdb.cli.attach.systemAttachTools
import com.mitsinsar.cdb.cli.devices.probeApp
import com.mitsinsar.cdb.cli.diagnosis.systemDiagnoseNoApp
import com.mitsinsar.cdb.cli.inspect.BrowserOpener
import com.mitsinsar.cdb.cli.inspect.InspectSetup
import com.mitsinsar.cdb.cli.inspect.awaitCtrlC
import com.mitsinsar.cdb.cli.kill.KillTools
import com.mitsinsar.cdb.cli.launch.LaunchCommandSetup
import com.mitsinsar.cdb.cli.launch.LaunchEnvironment
import com.mitsinsar.cdb.cli.launch.LauncherSetup
import com.mitsinsar.cdb.cli.launch.locateBundledAgent
import com.mitsinsar.cdb.cli.launch.locateBundledPlugin
import com.mitsinsar.cdb.cli.launch.ownCliJar
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.logcat.LogcatSetup
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.marks.systemMarkStore
import com.mitsinsar.cdb.cli.mcp.CliCdbTools
import com.mitsinsar.cdb.cli.mcp.CliToolsSetup
import com.mitsinsar.cdb.cli.mcp.LifecycleSetup
import com.mitsinsar.cdb.cli.mcp.MCP_PARAMETER_NAMES
import com.mitsinsar.cdb.cli.mcp.McpRecorder
import com.mitsinsar.cdb.cli.mcp.McpRecorderSetup
import com.mitsinsar.cdb.cli.mcp.McpToolsSession
import com.mitsinsar.cdb.cli.quit.awaitProcessExit
import com.mitsinsar.cdb.cli.stop.AppStopper
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.connection.sendOnce
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import com.mitsinsar.cdb.inspector.startInspector
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.request.Command
import java.time.ZoneId
import java.util.UUID

private const val OS_NAME_PROPERTY = "os.name"

internal fun cliRunner(directory: AppDirectory): CommandRunner {
    val setup = RunnerSetup(directory, CLI_FLAG_NAMES, systemMarkStore(directory.home), systemDiagnoseNoApp(directory))
    return CommandRunner(setup, ::sendOnce)
}

internal fun cliToolsSetup(
    directory: AppDirectory,
    marks: MarkStore,
): CliToolsSetup =
    CliToolsSetup(
        directory = directory,
        runner =
            CommandRunner(
                RunnerSetup(directory, MCP_PARAMETER_NAMES, marks, systemDiagnoseNoApp(directory)),
                ::sendOnce,
            ),
        probe = ::probeApp,
        killTools = killTools(directory),
        launcher =
            LauncherSetup(directory, ::askLaunchedInfo, launchEnvironment(isConsoleTerminal()), System.err::println),
        attachTools = systemAttachTools(::askLaunchedInfo, ::monotonicMillis),
        bundledAgent = launchEnvironment(isConsoleTerminal()).bundledAgent,
        clock = ::monotonicMillis,
        lifecycle = LifecycleSetup(::isProcessAlive, ::awaitProcessExit, ZoneId.systemDefault()),
        marks = marks,
        diagnoseNoApp = systemDiagnoseNoApp(directory),
    )

internal fun mcpToolsSession(directory: AppDirectory): McpToolsSession {
    val setup = cliToolsSetup(directory, MemoryMarkStore())
    val recorder = McpRecorder(McpRecorderSetup(setup.runner, ::monotonicMillis, Thread::sleep, ::recordingThread))
    return McpToolsSession(CliCdbTools(setup, recorder), recorder)
}

private fun recordingThread(
    name: String,
    task: Runnable,
): Thread = Thread(task, name)

internal fun logcatSetup(directory: AppDirectory): LogcatSetup =
    LogcatSetup(
        runner = cliRunner(directory),
        records = LaunchRecordStore(directory.home, System.err::println),
        isAlive = ::isProcessAlive,
        awaitExit = ::awaitProcessExit,
        clock = ::monotonicMillis,
        pause = Thread::sleep,
        zone = ZoneId.systemDefault(),
        diagnoseNoApp = systemDiagnoseNoApp(directory),
    )

internal fun launchCommandSetup(
    directory: AppDirectory,
    isStderrTerminal: Boolean,
): LaunchCommandSetup =
    LaunchCommandSetup(
        ::askLaunchedInfo,
        launchEnvironment(isStderrTerminal),
        LaunchRecordStore(directory.home, System.err::println),
        systemDiagnoseNoApp(directory),
    )

internal fun askLaunchedInfo(
    app: PortFile,
    readTimeoutMs: Long,
): ClientResult = sendOnce(app, Command.Info, readTimeoutMs)

internal fun killTools(directory: AppDirectory): KillTools =
    KillTools(
        stopper = AppStopper(::monotonicMillis, directory::removeStale),
        findProcess = { pid -> ProcessHandle.of(pid).orElse(null) },
        askInfo = { app -> sendOnce(app, Command.Info) },
        diagnoseNoApp = systemDiagnoseNoApp(directory),
    )

internal fun launchEnvironment(isStderrTerminal: Boolean): LaunchEnvironment =
    LaunchEnvironment(
        variables = System.getenv(),
        bundledAgent = ownCliJar()?.let(::locateBundledAgent),
        bundledPlugin = ownCliJar()?.let(::locateBundledPlugin),
        clock = ::monotonicMillis,
        pause = Thread::sleep,
        newLaunchId = { UUID.randomUUID().toString() },
        isStderrTerminal = isStderrTerminal,
        osName = System.getProperty(OS_NAME_PROPERTY),
        launchedJvmAttach = LaunchAttach(jvmAttachForThisRuntime()),
    )

internal fun inspectSetup(directory: AppDirectory): InspectSetup =
    InspectSetup(
        cliRunner(directory),
        ::startInspector,
        BrowserOpener(System.getProperty(OS_NAME_PROPERTY))::open,
        ::awaitCtrlC,
    )
