package dev.cdb.cli

import dev.cdb.cli.attach.systemAttachTools
import dev.cdb.cli.devices.probeApp
import dev.cdb.cli.inspect.BrowserOpener
import dev.cdb.cli.inspect.InspectSetup
import dev.cdb.cli.inspect.awaitCtrlC
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchCommandSetup
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.launch.locateBundledAgent
import dev.cdb.cli.launch.ownCliJar
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.logcat.LogcatSetup
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.marks.systemMarkStore
import dev.cdb.cli.mcp.CliCdbTools
import dev.cdb.cli.mcp.CliToolsSetup
import dev.cdb.cli.mcp.LifecycleSetup
import dev.cdb.cli.mcp.MCP_PARAMETER_NAMES
import dev.cdb.cli.mcp.McpRecorder
import dev.cdb.cli.mcp.McpRecorderSetup
import dev.cdb.cli.mcp.McpToolsSession
import dev.cdb.cli.quit.awaitProcessExit
import dev.cdb.cli.stop.AppStopper
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.connection.sendOnce
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.isProcessAlive
import dev.cdb.inspector.startInspector
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.request.Command
import java.time.ZoneId
import java.util.UUID

private const val OS_NAME_PROPERTY = "os.name"

internal fun cliRunner(directory: AppDirectory): CommandRunner =
    CommandRunner(RunnerSetup(directory, CLI_FLAG_NAMES, systemMarkStore(directory.home)), ::sendOnce)

internal fun cliToolsSetup(
    directory: AppDirectory,
    marks: MarkStore,
): CliToolsSetup =
    CliToolsSetup(
        directory = directory,
        runner = CommandRunner(RunnerSetup(directory, MCP_PARAMETER_NAMES, marks), ::sendOnce),
        probe = ::probeApp,
        killTools = killTools(directory),
        launcher =
            LauncherSetup(directory, ::askLaunchedInfo, launchEnvironment(isConsoleTerminal()), System.err::println),
        attachTools = systemAttachTools(::askLaunchedInfo, ::monotonicMillis),
        bundledAgent = launchEnvironment(isConsoleTerminal()).bundledAgent,
        clock = ::monotonicMillis,
        lifecycle = LifecycleSetup(::isProcessAlive, ::awaitProcessExit, ZoneId.systemDefault()),
        marks = marks,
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
    )

internal fun launchCommandSetup(
    directory: AppDirectory,
    isStderrTerminal: Boolean,
): LaunchCommandSetup =
    LaunchCommandSetup(
        ::askLaunchedInfo,
        launchEnvironment(isStderrTerminal),
        LaunchRecordStore(directory.home, System.err::println),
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
    )

internal fun launchEnvironment(isStderrTerminal: Boolean): LaunchEnvironment =
    LaunchEnvironment(
        variables = System.getenv(),
        bundledAgent = ownCliJar()?.let(::locateBundledAgent),
        clock = ::monotonicMillis,
        pause = Thread::sleep,
        newLaunchId = { UUID.randomUUID().toString() },
        isStderrTerminal = isStderrTerminal,
        osName = System.getProperty(OS_NAME_PROPERTY),
    )

internal fun inspectSetup(directory: AppDirectory): InspectSetup =
    InspectSetup(
        cliRunner(directory),
        ::startInspector,
        BrowserOpener(System.getProperty(OS_NAME_PROPERTY))::open,
        ::awaitCtrlC,
    )
