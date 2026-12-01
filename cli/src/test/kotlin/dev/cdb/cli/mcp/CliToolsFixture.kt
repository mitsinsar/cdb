package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.allAliveAppDirectory
import dev.cdb.cli.attach.FakeClock
import dev.cdb.cli.attach.FakeJvmAttach
import dev.cdb.cli.attach.attachToolsOf
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.devices.ProbeResult
import dev.cdb.cli.ignoreWarning
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.stop.AppStopper
import dev.cdb.protocol.request.Command
import java.nio.file.Path
import java.time.ZoneId

private val notAsked = ClientResult.Refused("not asked in these tests")

internal fun cliToolsAnswering(
    home: Path,
    hasExited: Boolean = true,
    send: (Command) -> ClientResult,
): CliCdbTools {
    val directory = allAliveAppDirectory(home)
    val stopper = AppStopper({ 0L }, directory::removeStale)
    val environment = LaunchEnvironment(emptyMap(), null, { 0L }, { _ -> }, { "launch-1" }, false)
    return CliCdbTools(
        CliToolsSetup(
            directory = directory,
            runner =
                CommandRunner(
                    RunnerSetup(directory, MCP_PARAMETER_NAMES, MemoryMarkStore()),
                ) { _, command, _ -> send(command) },
            probe = { portFile -> ProbeResult.Stale(portFile) },
            killTools = KillTools(stopper, { _ -> null }, { _ -> notAsked }),
            launcher = LauncherSetup(directory, { _, _ -> notAsked }, environment, ignoreWarning),
            attachTools = attachToolsOf(FakeJvmAttach(), FakeClock()),
            bundledAgent = null,
            clock = { 0L },
            lifecycle = LifecycleSetup({ true }, { _, _ -> hasExited }, ZoneId.of("UTC")),
        ),
    )
}
