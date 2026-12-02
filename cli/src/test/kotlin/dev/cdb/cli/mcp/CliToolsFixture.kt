package dev.cdb.cli.mcp

import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.attach.FakeClock
import dev.cdb.cli.attach.FakeJvmAttach
import dev.cdb.cli.attach.attachToolsOf
import dev.cdb.cli.devices.ProbeResult
import dev.cdb.cli.environment.MAC_OS
import dev.cdb.cli.kill.KillTools
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LauncherSetup
import dev.cdb.cli.marks.MarkStore
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.stop.AppStopper
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.ignoreWarning
import dev.cdb.mcp.tools.cdb.RecordRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import java.nio.file.Path
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicLong

private val notAsked = ClientResult.Refused("not asked in these tests")

private data class FixtureState(
    val hasExited: Boolean,
    val marks: MarkStore,
)

internal fun cliToolsAnswering(
    home: Path,
    hasExited: Boolean = true,
    send: (Command) -> ClientResult,
): CliCdbTools = cliToolsOf(home, FixtureState(hasExited, MemoryMarkStore()), send)

internal fun cliToolsRemembering(
    home: Path,
    marks: MarkStore,
    send: (Command) -> ClientResult,
): CliCdbTools = cliToolsOf(home, FixtureState(hasExited = true, marks), send)

internal class RecordingFixture(
    val tools: CliCdbTools,
    private val recorder: McpRecorder,
) : AutoCloseable {
    fun record(request: RecordRequest): ToolAnswer = tools.record(request)

    override fun close() {
        recorder.close()
    }
}

internal fun cliToolsRecording(
    home: Path,
    send: (Command) -> ClientResult,
): RecordingFixture = fixtureOf(home, FixtureState(hasExited = true, MemoryMarkStore()), send)

private fun cliToolsOf(
    home: Path,
    state: FixtureState,
    send: (Command) -> ClientResult,
): CliCdbTools = fixtureOf(home, state, send).tools

private fun fixtureOf(
    home: Path,
    state: FixtureState,
    send: (Command) -> ClientResult,
): RecordingFixture {
    val directory = allAliveAppDirectory(home)
    val runner =
        CommandRunner(RunnerSetup(directory, MCP_PARAMETER_NAMES, state.marks)) { _, command, _ -> send(command) }
    val recorder = McpRecorder(fakeTimeRecorderSetup(runner))
    return RecordingFixture(CliCdbTools(toolsSetupOf(directory, runner, state), recorder), recorder)
}

private fun fakeTimeRecorderSetup(runner: CommandRunner): McpRecorderSetup {
    val nowMs = AtomicLong()
    return McpRecorderSetup(
        runner,
        nowMs::get,
        { pauseMs -> nowMs.addAndGet(pauseMs) },
        { name, task -> Thread(task, name) },
    )
}

private fun toolsSetupOf(
    directory: AppDirectory,
    runner: CommandRunner,
    state: FixtureState,
): CliToolsSetup {
    val stopper = AppStopper({ 0L }, directory::removeStale)
    val environment = LaunchEnvironment(emptyMap(), null, { 0L }, { _ -> }, { "launch-1" }, false, MAC_OS)
    return CliToolsSetup(
        directory = directory,
        runner = runner,
        probe = { portFile -> ProbeResult.Stale(portFile) },
        killTools = KillTools(stopper, { _ -> null }, { _ -> notAsked }),
        launcher = LauncherSetup(directory, { _, _ -> notAsked }, environment, ignoreWarning),
        attachTools = attachToolsOf(FakeJvmAttach(), FakeClock()),
        bundledAgent = null,
        clock = { 0L },
        lifecycle = LifecycleSetup({ true }, { _, _ -> state.hasExited }, ZoneId.of("UTC")),
        marks = state.marks,
    )
}
