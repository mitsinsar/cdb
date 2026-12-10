package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.launch.bundle.LaunchedJvmAttach
import com.mitsinsar.cdb.cli.launch.bundle.OwnRuntimeAgentLoader
import com.mitsinsar.cdb.cli.onShutdown
import com.mitsinsar.cdb.cli.stop.AppStopper
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.discovery.PortFile
import java.nio.file.Files
import java.nio.file.Path

private const val STOP_ON_SHUTDOWN_THREAD_NAME = "cdb-launch-stop-on-shutdown"

internal data class LaunchEnvironment(
    val variables: Map<String, String>,
    val bundledAgent: Path?,
    val bundledPlugin: Path?,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val newLaunchId: () -> String,
    val isStderrTerminal: Boolean,
    val osName: String,
    val launchedJvmAttach: LaunchedJvmAttach,
)

internal data class LauncherSetup(
    val directory: AppDirectory,
    val askInfo: (PortFile, Long) -> ClientResult,
    val environment: LaunchEnvironment,
    val warn: (String) -> Unit,
)

internal fun launcherFor(
    setup: LauncherSetup,
    reportStage: (StageReport) -> Unit,
): Launcher {
    val environment = setup.environment
    val tools =
        LaunchTools(
            AppProcessStarter(
                hangupGuardFor(environment.osName, environment.variables, Files::isExecutable),
                setup.warn,
            ),
            ReadinessWatch(setup.directory, setup.askInfo, environment.pause),
            LaunchStopper(setup.directory, AppStopper(environment.clock, setup.directory::removeStale), setup.warn),
            RunningLaunches(setup.directory, ::liveCommandLines),
            OwnRuntimeAgentLoader(environment.launchedJvmAttach, environment.clock, environment.pause),
            environment.clock,
            System::currentTimeMillis,
        ) { action -> onShutdown(STOP_ON_SHUTDOWN_THREAD_NAME, action) }
    return Launcher(tools, reportStage)
}

internal fun stageReportingLauncherFor(setup: LauncherSetup): Launcher =
    launcherFor(setup) { report ->
        if (setup.environment.isStderrTerminal) setup.warn(stageMessage(report))
    }

internal fun launchContextOf(
    environment: LaunchEnvironment,
    cdbHome: Path,
): LaunchContext =
    LaunchContext(
        environment.variables,
        environment.bundledAgent,
        environment.bundledPlugin,
        environment.newLaunchId(),
        cdbHome.toAbsolutePath(),
        Path.of("").toAbsolutePath(),
        environment.osName,
    )
