package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.environment.MAC_OS
import com.mitsinsar.cdb.cli.kill.CheckedApp
import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LaunchResult
import com.mitsinsar.cdb.cli.launch.LaunchSpec
import com.mitsinsar.cdb.cli.launch.LaunchedApp
import com.mitsinsar.cdb.cli.launch.RunningLaunch
import com.mitsinsar.cdb.cli.launch.RunningProcess
import com.mitsinsar.cdb.cli.launch.StartedLaunch
import com.mitsinsar.cdb.cli.launchrecord.LaunchLookup
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecordStore
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import com.mitsinsar.cdb.cli.restart.PreviousStop
import com.mitsinsar.cdb.cli.restart.RestartOutcome
import com.mitsinsar.cdb.cli.restart.RestartPrinter
import com.mitsinsar.cdb.cli.restart.RestartRefusalText
import com.mitsinsar.cdb.cli.restart.RestartTools
import com.mitsinsar.cdb.cli.selection.noDiagnosis
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.StopResult
import com.mitsinsar.cdb.cli.stop.StoppedApp
import com.mitsinsar.cdb.cli.stop.VerifiedApp
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.client.writePortFile
import com.mitsinsar.cdb.mcp.tools.cdb.RestartRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ScaleSetting
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private const val OLD_LAUNCH = "launch-1"
private const val NEW_LAUNCH = "launch-2"

class RestartCallTest {
    @TempDir
    lateinit var home: Path

    private val oldApp = samplePortFile(pid = 4812L, name = "SampleAppKt").copy(launchId = OLD_LAUNCH)
    private val newApp = samplePortFile(pid = 4901L, name = "SampleAppKt").copy(launchId = NEW_LAUNCH)

    @Test
    fun `answers the restart`() {
        val store = LaunchRecordStore(home) {}
        store.write(sampleRecord(launchId = OLD_LAUNCH).copy(workingDirectory = home.toString()))
        writePortFile(home, oldApp)
        val call =
            RestartCall(LaunchLookup(allAliveAppDirectory(home), store, noDiagnosis)) { warn -> fakeTools(store, warn) }

        val answer = call.restart(RestartRequest()) as ToolAnswer.Succeeded

        val restarted =
            RestartOutcome.Restarted(
                LaunchedApp(newApp, NEW_LAUNCH, logFile = null),
                4812L,
                PreviousStop.GRACEFUL,
            )
        assertEquals(RestartPrinter.text(restarted), answer.text)
        assertEquals(RestartPrinter.json(restarted), answer.json)
    }

    @Test
    fun `records the locale given to restart`() {
        val store = LaunchRecordStore(home) {}
        store.write(sampleRecord(launchId = OLD_LAUNCH).copy(workingDirectory = home.toString()))
        writePortFile(home, oldApp)
        val call =
            RestartCall(LaunchLookup(allAliveAppDirectory(home), store, noDiagnosis)) { warn -> fakeTools(store, warn) }

        call.restart(RestartRequest(locale = "fr-FR", scale = ScaleSetting.Value(3.0)))

        val recorded = store.list().single().launch
        assertEquals(listOf("fr-FR", "3"), listOf(recorded.locale, recorded.scale))
    }

    @Test
    fun `drops a recorded scale given system`() {
        val store = LaunchRecordStore(home) {}
        val recordedScale = sampleRecord(launchId = OLD_LAUNCH).launch.copy(scale = "3")
        store.write(
            sampleRecord(launchId = OLD_LAUNCH).copy(workingDirectory = home.toString(), launch = recordedScale),
        )
        writePortFile(home, oldApp)
        val call =
            RestartCall(LaunchLookup(allAliveAppDirectory(home), store, noDiagnosis)) { warn -> fakeTools(store, warn) }

        call.restart(RestartRequest(scale = ScaleSetting.Text("system")))

        assertEquals(
            null,
            store
                .list()
                .single()
                .launch.scale,
        )
    }

    @Test
    fun `refuses a time zone with the parameter name`() {
        val store = LaunchRecordStore(home) {}
        store.write(sampleRecord(launchId = OLD_LAUNCH).copy(workingDirectory = home.toString()))
        writePortFile(home, oldApp)
        val call =
            RestartCall(LaunchLookup(allAliveAppDirectory(home), store, noDiagnosis)) { warn -> fakeTools(store, warn) }

        val answer = call.restart(RestartRequest(timeZone = "CET+1"))

        val expected = "\"timeZone\" needs a time zone ID such as Europe/Berlin or UTC, not \"CET+1\"."
        assertEquals(ToolAnswer.Failed(expected), answer)
    }

    @Test
    fun `fails for an attached app`() {
        writePortFile(home, samplePortFile(pid = 4812L, name = "SampleAppKt").copy(isAttached = true))

        val answer = cliToolsAnswering(home) { ClientResult.Refused("not asked") }.restart(RestartRequest())

        assertEquals(ToolAnswer.Failed(RestartRefusalText.attached("SampleAppKt (pid 4812)")), answer)
    }

    private fun fakeTools(
        store: LaunchRecordStore,
        warn: (String) -> Unit,
    ): RestartTools =
        RestartTools(
            identityCheck = { portFile -> CheckedApp.Verified(VerifiedApp(portFile, ProcessHandle.current())) },
            stop = { apps, _: StopPlan -> apps.map { app -> StoppedApp(app.portFile, StopResult.Graceful) } },
            launch = { spec, _ -> launch(spec) },
            store = store,
            contextFor = {
                LaunchContext(
                    emptyMap(),
                    Path.of("/opt/cdb/cdb-agent.jar"),
                    null,
                    NEW_LAUNCH,
                    home,
                    home,
                    MAC_OS,
                )
            },
            warn = warn,
        )

    private fun launch(spec: LaunchSpec): LaunchResult {
        val started = StartedLaunch(RunningProcess(), NEW_LAUNCH)
        val running = RunningLaunch(spec.target, started, logFile = null, tee = null, initScript = null)
        return LaunchResult.Ready(LaunchedApp(newApp, NEW_LAUNCH, logFile = null), emptyList(), running)
    }
}
