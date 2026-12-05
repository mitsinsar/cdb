package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.attach.FakeClock
import com.mitsinsar.cdb.cli.attach.FakeJvmAttach
import com.mitsinsar.cdb.cli.attach.attachToolsOf
import com.mitsinsar.cdb.cli.devices.ProbeResult
import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.kill.KillTools
import com.mitsinsar.cdb.cli.launch.LaunchEnvironment
import com.mitsinsar.cdb.cli.launch.LauncherSetup
import com.mitsinsar.cdb.cli.launch.StubLaunchedJvmAttach
import com.mitsinsar.cdb.cli.launch.bundle.JvmPids
import com.mitsinsar.cdb.cli.marks.MarkStore
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.selection.DiagnoseNoApp
import com.mitsinsar.cdb.cli.selection.DiagnosisLine
import com.mitsinsar.cdb.cli.stop.AppStopper
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.ignoreWarning
import com.mitsinsar.cdb.mcp.tools.cdb.RecordRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import java.nio.file.Path
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicLong

private val notAsked = ClientResult.Refused("not asked in these tests")

private data class FixtureState(
    val hasExited: Boolean,
    val marks: MarkStore,
    val osName: String = MAC_OS,
    val elapsedMs: AtomicLong = AtomicLong(),
    val diagnosis: List<DiagnosisLine> = emptyList(),
) {
    fun waitForExit(waitMs: Long): Boolean {
        elapsedMs.addAndGet(waitMs)
        return hasExited
    }

    val diagnoseNoApp: DiagnoseNoApp = { _ -> diagnosis }
}

internal fun cliToolsAnswering(
    home: Path,
    hasExited: Boolean = true,
    send: (Command) -> ClientResult,
): CliCdbTools = cliToolsOf(home, FixtureState(hasExited, MemoryMarkStore()), send)

internal fun cliToolsDiagnosing(
    home: Path,
    diagnosis: List<DiagnosisLine>,
    send: (Command) -> ClientResult,
): CliCdbTools = cliToolsOf(home, FixtureState(hasExited = true, MemoryMarkStore(), diagnosis = diagnosis), send)

internal fun cliToolsOnSystem(
    home: Path,
    osName: String,
    send: (Command) -> ClientResult,
): CliCdbTools = cliToolsOf(home, FixtureState(hasExited = true, MemoryMarkStore(), osName), send)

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
        CommandRunner(RunnerSetup(directory, MCP_PARAMETER_NAMES, state.marks, state.diagnoseNoApp)) { _, command, _ ->
            send(command)
        }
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
    val noJvms = StubLaunchedJvmAttach(JvmPids.Listed(emptySet()))
    val environment =
        LaunchEnvironment(emptyMap(), null, null, { 0L }, { _ -> }, { "launch-1" }, false, state.osName, noJvms)
    return CliToolsSetup(
        directory = directory,
        runner = runner,
        probe = { portFile -> ProbeResult.Stale(portFile) },
        killTools = KillTools(stopper, { _ -> null }, { _ -> notAsked }, state.diagnoseNoApp),
        launcher = LauncherSetup(directory, { _, _ -> notAsked }, environment, ignoreWarning),
        attachTools = attachToolsOf(FakeJvmAttach(), FakeClock()),
        bundledAgent = null,
        clock = state.elapsedMs::get,
        lifecycle = LifecycleSetup({ true }, { _, waitMs -> state.waitForExit(waitMs) }, ZoneId.of("UTC")),
        marks = state.marks,
        diagnoseNoApp = state.diagnoseNoApp,
    )
}
