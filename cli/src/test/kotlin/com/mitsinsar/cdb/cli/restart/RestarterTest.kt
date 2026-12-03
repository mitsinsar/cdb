package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.KillText
import com.mitsinsar.cdb.cli.environment.CLI_ENVIRONMENT_NAMES
import com.mitsinsar.cdb.cli.environment.EnvironmentText
import com.mitsinsar.cdb.cli.environment.GivenEnvironment
import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.kill.CheckedApp
import com.mitsinsar.cdb.cli.launch.BundleMode
import com.mitsinsar.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import com.mitsinsar.cdb.cli.launch.GRADLE_LAUNCH_TIMEOUT_MS
import com.mitsinsar.cdb.cli.launch.LAUNCH_FLAGS
import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LaunchResult
import com.mitsinsar.cdb.cli.launch.LaunchSettings
import com.mitsinsar.cdb.cli.launch.LaunchSpec
import com.mitsinsar.cdb.cli.launch.LaunchTarget
import com.mitsinsar.cdb.cli.launch.LaunchText
import com.mitsinsar.cdb.cli.launch.LaunchedApp
import com.mitsinsar.cdb.cli.launch.RunningLaunch
import com.mitsinsar.cdb.cli.launch.RunningProcess
import com.mitsinsar.cdb.cli.launch.StartedLaunch
import com.mitsinsar.cdb.cli.launch.writeSampleBundle
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.launchrecord.launchRecordPath
import com.mitsinsar.cdb.cli.launchrecord.sampleArguments
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import com.mitsinsar.cdb.cli.mcp.LAUNCH_PARAMETERS
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.cli.stop.VerifiedApp
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val OLD_LAUNCH = "launch-1"
private const val NEW_LAUNCH = "launch-2"
private const val STOP_TIMEOUT_MS = 5_000L
private const val GIVEN_TIMEOUT_MS = 12_000L

class RestarterTest {
    @TempDir
    lateinit var home: Path

    private val oldApp = samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = OLD_LAUNCH)
    private val newApp = samplePortFile(pid = 4901L, name = "SampleAppKt").copy(launchId = NEW_LAUNCH)
    private val record by lazy { sampleRecord(launchId = OLD_LAUNCH).copy(workingDirectory = home.toString()) }
    private val store by lazy { LaunchRecordStore(home) {} }
    private val settings =
        RestartSettings(
            emptyMap(),
            STOP_TIMEOUT_MS,
            timeoutMs = null,
            isKeptOnFailure = false,
            environment = GivenEnvironment.NONE,
            names = LAUNCH_FLAGS,
        )
    private val stopCalls = mutableListOf<Pair<List<VerifiedApp>, StopPlan>>()
    private val launches = mutableListOf<Pair<LaunchSpec, LaunchSettings>>()
    private var stopResult: StopResult = StopResult.Graceful
    private var launchFailure: CommandFailure? = null
    private val warnings = mutableListOf<String>()
    private var checkedAs: (PortFile) -> CheckedApp = { portFile ->
        CheckedApp.Verified(VerifiedApp(portFile, ProcessHandle.current()))
    }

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

        assertFalse(Files.exists(launchRecordPath(home, OLD_LAUNCH)))
        assertTrue(Files.exists(launchRecordPath(home, NEW_LAUNCH)))
    }

    @Test
    fun `records the environment given on restart`() {
        store.write(record)

        restarter().restart(running(), settings.copy(environment = GivenEnvironment.NONE.copy(locale = "fr-FR")))

        assertEquals(
            "fr-FR",
            store
                .list()
                .single()
                .launch.locale,
        )
    }

    @Test
    fun `refuses an environment flag before stopping`() {
        val outcome =
            restarter().restart(
                running(),
                settings.copy(environment = GivenEnvironment.NONE.copy(scale = "9")),
            )

        val expected = CommandFailure(ExitCode.BAD_USAGE, EnvironmentText(CLI_ENVIRONMENT_NAMES).notAScale("9"))
        assertEquals(RestartOutcome.Failed(expected), outcome)
        assertEquals(0, stopCalls.size)
    }

    @Test
    fun `keeps the old record when the new one cannot be written`() {
        store.write(record)
        Files.createDirectories(launchRecordPath(home, NEW_LAUNCH))

        restarter().restart(running(), settings)

        assertTrue(Files.exists(launchRecordPath(home, OLD_LAUNCH)))
        assertTrue(warnings.any { warning -> warning.endsWith(RestartText.keptOldRecord(OLD_LAUNCH)) }, "$warnings")
    }

    @Test
    fun `reports a new launch that is not ready`() {
        store.write(record)
        val notReady = CommandFailure(ExitCode.CHECK_FAILED, "SampleAppKt was not ready in 30s.")
        launchFailure = notReady

        val outcome = restarter().restart(running(), settings)

        assertEquals(RestartOutcome.Failed(notReady), outcome)
        assertTrue(Files.exists(launchRecordPath(home, OLD_LAUNCH)))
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

    @Test
    fun `waits the gradle default when a gradle launch is restarted without a timeout`() {
        Files.createFile(home.resolve("gradlew"))

        restarter().restart(RestartTarget.Stopped(gradleRecord()), settings)

        assertEquals(GRADLE_LAUNCH_TIMEOUT_MS, launches.single().second.timeoutMs)
    }

    @Test
    fun `waits the launch default when a jar launch is restarted without a timeout`() {
        restarter().restart(running(), settings)

        assertEquals(DEFAULT_LAUNCH_TIMEOUT_MS, launches.single().second.timeoutMs)
    }

    @Test
    fun `waits the given timeout when a gradle launch is restarted with one`() {
        Files.createFile(home.resolve("gradlew"))

        restarter().restart(RestartTarget.Stopped(gradleRecord()), settings.copy(timeoutMs = GIVEN_TIMEOUT_MS))

        assertEquals(GIVEN_TIMEOUT_MS, launches.single().second.timeoutMs)
    }

    @Test
    fun `refuses an unreadable record before stopping`() {
        val unreadable = record.copy(launch = record.launch.copy(until = "someday"))

        val outcome = restarter().restart(RestartTarget.Running(oldApp, unreadable, listOf(oldApp)), settings)

        val expected = CommandFailure(ExitCode.BAD_USAGE, LaunchText.unknownStoredValue("until", "someday"))
        assertEquals(RestartOutcome.Failed(expected), outcome)
        assertEquals(0, stopCalls.size)
    }

    @Test
    fun `refuses a record it cannot build a launch from before stopping`() {
        val withoutTarget = record.copy(launch = sampleArguments(jar = null))

        val outcome = restarter().restart(RestartTarget.Running(oldApp, withoutTarget, listOf(oldApp)), settings)

        assertEquals(ExitCode.BAD_USAGE, (outcome as RestartOutcome.Failed).failure.exitCode)
        assertEquals(0, stopCalls.size)
        assertEquals(0, launches.size)
    }

    @Test
    fun `refuses an env value the launch did not have before stopping`() {
        val outcome = restarter().restart(running(), settings.copy(env = mapOf("FOO" to "1")))

        val message = RestartRefusalText.envUnexpected(listOf("FOO"), "SampleAppKt")
        assertEquals(RestartOutcome.Failed(CommandFailure(ExitCode.BAD_USAGE, message)), outcome)
        assertEquals(0, stopCalls.size)
    }

    @Test
    fun `refuses an app it cannot verify without stopping anything`() {
        checkedAs = { portFile -> CheckedApp.Unverifiable(portFile) }

        val outcome = restarter().restart(running(), settings)

        val expected = CommandFailure(ExitCode.CHECK_FAILED, KillText.unverifiable("SampleAppKt (pid 4812)", 4812L))
        assertEquals(RestartOutcome.Failed(expected), outcome)
        assertEquals(0, stopCalls.size)
        assertEquals(0, launches.size)
    }

    @Test
    fun `stops every app of the launch together`() {
        val helper = samplePortFile(pid = 4813L, name = "Helper").copy(launchId = OLD_LAUNCH)

        restarter().restart(RestartTarget.Running(oldApp, record, listOf(oldApp, helper)), settings)

        assertEquals(listOf(listOf(oldApp, helper)), stopCalls.map { (apps, _) -> apps.map(VerifiedApp::portFile) })
    }

    @Test
    fun `shows the bundle warnings when a packaged app is restarted`() {
        val bundle = writeSampleBundle(home, appJavaVersion = "17")
        val java = Files.createFile(home.resolve("java"))
        val bundled = sampleArguments(jar = null).copy(bundle = bundle.toString(), java = java.toString())

        restarter().restart(RestartTarget.Stopped(record.copy(launch = bundled)), settings)

        assertTrue(warnings.any { warning -> warning.contains("Cannot read which Java $java is") }, "$warnings")
        assertTrue(launches.single().first.target is LaunchTarget.Bundle)
    }

    @Test
    fun `restarts a packaged app launch from another folder`() {
        val bundle = writeSampleBundle(home, appJavaVersion = "17")
        val bundled = sampleArguments(jar = null).copy(bundle = bundle.toString(), ownRuntime = true)
        val elsewhere = Files.createDirectories(home.resolve("elsewhere"))
        val fromElsewhere = record.copy(workingDirectory = elsewhere.toString(), launch = bundled)

        restarter().restart(RestartTarget.Stopped(fromElsewhere), settings)

        val target = launches.single().first.target as LaunchTarget.Bundle
        assertEquals(bundle, target.bundle.root)
        assertEquals(BundleMode.OWN_RUNTIME, target.mode)
    }

    @Test
    fun `refuses before stopping when the recorded packaged app is gone`() {
        val gone = home.resolve("Gone.app")
        val bundled = sampleArguments(jar = null).copy(bundle = gone.toString())

        val outcome =
            restarter().restart(RestartTarget.Running(oldApp, record.copy(launch = bundled), listOf(oldApp)), settings)

        val expected = CommandFailure(ExitCode.BAD_USAGE, RestartRefusalText.bundleGone(gone.toString()))
        assertEquals(RestartOutcome.Failed(expected), outcome)
        assertEquals(0, stopCalls.size)
        assertEquals(0, launches.size)
    }

    @Test
    fun `names the mcp parameters when a packaged app restarted through mcp is refused`() {
        val bundle = writeSampleBundle(home, appJavaVersion = "17", modules = "java.base java.desktop")
        val bundled = sampleArguments(jar = null).copy(bundle = bundle.toString(), ownRuntime = true)

        val outcome =
            restarter().restart(
                RestartTarget.Stopped(record.copy(launch = bundled)),
                settings.copy(names = LAUNCH_PARAMETERS),
            )

        val message = (outcome as RestartOutcome.Failed).failure.message
        assertTrue(message.endsWith("Run it on a full JDK: drop \"ownRuntime\"."), message)
    }

    private fun running(): RestartTarget = RestartTarget.Running(oldApp, record, listOf(oldApp))

    private fun gradleRecord(): LaunchRecord = record.copy(launch = sampleArguments(jar = null).copy(gradle = true))

    private fun launchedApp(): LaunchedApp = LaunchedApp(newApp, NEW_LAUNCH, logFile = null)

    private fun restarter(): Restarter =
        Restarter(
            RestartTools(
                identityCheck = { portFile -> checkedAs(portFile) },
                stop = ::stop,
                launch = ::launch,
                store = store,
                contextFor = {
                    LaunchContext(
                        emptyMap(),
                        Path.of("/opt/cdb/cdb-agent.jar"),
                        Path.of("/opt/cdb/plugin/cdb-gradle-plugin.jar"),
                        NEW_LAUNCH,
                        home,
                        home,
                        MAC_OS,
                    )
                },
                warn = { warning -> warnings += warning },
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
        val running = RunningLaunch(spec.target, started, logFile = null, tee = null, initScript = null)
        return LaunchResult.Ready(launchedApp(), emptyList(), running)
    }
}
