package dev.cdb.cli.restart

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.kill.CheckedApp
import dev.cdb.cli.launch.LaunchContext
import dev.cdb.cli.launch.LaunchResult
import dev.cdb.cli.launch.LaunchSettings
import dev.cdb.cli.launch.LaunchSpec
import dev.cdb.cli.launch.LaunchedApp
import dev.cdb.cli.launch.RunningLaunch
import dev.cdb.cli.launch.RunningProcess
import dev.cdb.cli.launch.StartedLaunch
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.launchrecord.sampleArguments
import dev.cdb.cli.launchrecord.sampleRecord
import dev.cdb.cli.samplePortFile
import dev.cdb.cli.stop.StopMode
import dev.cdb.cli.stop.StopPlan
import dev.cdb.cli.stop.StopResult
import dev.cdb.cli.stop.StoppedApp
import dev.cdb.cli.stop.VerifiedApp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val OLD_LAUNCH = "launch-1"
private const val NEW_LAUNCH = "launch-2"
private const val STOP_TIMEOUT_MS = 5_000L

class RestarterTest {
    @TempDir
    lateinit var home: Path

    private val oldApp = samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = OLD_LAUNCH)
    private val newApp = samplePortFile(pid = 4901L, name = "SampleAppKt").copy(launchId = NEW_LAUNCH)
    private val record by lazy { sampleRecord(launchId = OLD_LAUNCH).copy(workingDirectory = home.toString()) }
    private val store by lazy { LaunchRecordStore(home) {} }
    private val settings = RestartSettings(emptyMap(), STOP_TIMEOUT_MS, timeoutMs = 30_000L, isKeptOnFailure = false)
    private val stopCalls = mutableListOf<Pair<List<VerifiedApp>, StopPlan>>()
    private val launches = mutableListOf<Pair<LaunchSpec, LaunchSettings>>()
    private var stopResult: StopResult = StopResult.Graceful
    private var launchFailure: CommandFailure? = null

    @Test
    fun `stops then starts the app again`() {
        val outcome = restarter().restart(running(), settings)

        assertEquals(RestartOutcome.Restarted(launchedApp(), 4812L, PreviousStop.GRACEFUL), outcome)
        assertEquals(listOf(listOf(oldApp)), stopCalls.map { (apps, _) -> apps.map(VerifiedApp::portFile) })
        assertEquals(StopPlan(StopMode.GRACEFUL_THEN_FORCED, STOP_TIMEOUT_MS), stopCalls.single().second)
        assertEquals(1, launches.size)
    }

    @Test
    fun `does not start when the app would not stop`() {
        stopResult = StopResult.StillRunning

        val outcome = restarter().restart(running(), settings) as RestartOutcome.Failed

        val expected = CommandFailure(ExitCode.CHECK_FAILED, RestartText.didNotStop("SampleAppKt (pid 4812)"))
        assertEquals(expected, outcome.failure)
        assertEquals(0, launches.size)
    }

    @Test
    fun `refuses before stopping when env values are missing`() {
        val withEnv = record.copy(launch = sampleArguments(envKeys = listOf("API_URL")))

        val outcome = restarter().restart(RestartTarget.Running(oldApp, withEnv, listOf(oldApp)), settings)

        val message = RestartRefusalText.envMissing("SampleAppKt", listOf("API_URL"))
        val expected = CommandFailure(ExitCode.BAD_USAGE, message)
        assertEquals(RestartOutcome.Failed(expected), outcome)
        assertEquals(0, stopCalls.size)
    }

    @Test
    fun `replaces the old record with the new one`() {
        store.write(record)

        restarter().restart(running(), settings)

        assertNull(store.read(OLD_LAUNCH))
        assertNotNull(store.read(NEW_LAUNCH))
    }

    @Test
    fun `reports a new launch that is not ready`() {
        store.write(record)
        val notReady = CommandFailure(ExitCode.CHECK_FAILED, "SampleAppKt was not ready in 30s.")
        launchFailure = notReady

        val outcome = restarter().restart(running(), settings)

        assertEquals(RestartOutcome.Failed(notReady), outcome)
        assertNotNull(store.read(OLD_LAUNCH))
    }

    @Test
    fun `starts a stopped app without stopping anything`() {
        val outcome = restarter().restart(RestartTarget.Stopped(record), settings)

        assertEquals(RestartOutcome.Restarted(launchedApp(), record.pid, PreviousStop.NOT_RUNNING), outcome)
        assertEquals(0, stopCalls.size)
    }

    @Test
    fun `runs the app where the first launch ran`() {
        restarter().restart(running(), settings)

        val spec = launches.single().first
        assertEquals(home, spec.options.cwd)
    }

    private fun running(): RestartTarget = RestartTarget.Running(oldApp, record, listOf(oldApp))

    private fun launchedApp(): LaunchedApp = LaunchedApp(newApp, NEW_LAUNCH, logFile = null)

    private fun restarter(): Restarter =
        Restarter(
            RestartTools(
                identityCheck = { portFile -> CheckedApp.Verified(VerifiedApp(portFile, ProcessHandle.current())) },
                stop = ::stop,
                launch = ::launch,
                store = store,
                contextFor = { LaunchContext(emptyMap(), Path.of("/opt/cdb/cdb-agent.jar"), NEW_LAUNCH, home, home) },
                warn = {},
            ),
        )

    private fun stop(
        apps: List<VerifiedApp>,
        plan: StopPlan,
    ): List<StoppedApp> {
        stopCalls += apps to plan
        return apps.map { app -> StoppedApp(app.portFile, stopResult) }
    }

    private fun launch(
        spec: LaunchSpec,
        launchSettings: LaunchSettings,
    ): LaunchResult {
        launches += spec to launchSettings
        val failure = launchFailure
        if (failure != null) return LaunchResult.Failed(failure)
        val started = StartedLaunch(RunningProcess(), NEW_LAUNCH)
        val running = RunningLaunch(spec.target, started, logFile = null, tee = null)
        return LaunchResult.Ready(launchedApp(), emptyList(), running)
    }
}
