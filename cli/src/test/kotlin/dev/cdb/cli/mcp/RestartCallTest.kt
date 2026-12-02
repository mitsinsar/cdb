package dev.cdb.cli.mcp

import dev.cdb.cli.environment.MAC_OS
import dev.cdb.cli.kill.CheckedApp
import dev.cdb.cli.launch.LaunchContext
import dev.cdb.cli.launch.LaunchResult
import dev.cdb.cli.launch.LaunchSpec
import dev.cdb.cli.launch.LaunchedApp
import dev.cdb.cli.launch.RunningLaunch
import dev.cdb.cli.launch.RunningProcess
import dev.cdb.cli.launch.StartedLaunch
import dev.cdb.cli.launchrecord.LaunchRecordStore
import dev.cdb.cli.launchrecord.sampleRecord
import dev.cdb.cli.restart.PreviousStop
import dev.cdb.cli.restart.RestartOutcome
import dev.cdb.cli.restart.RestartPrinter
import dev.cdb.cli.restart.RestartRefusalText
import dev.cdb.cli.restart.RestartTools
import dev.cdb.cli.stop.StopPlan
import dev.cdb.cli.stop.StopResult
import dev.cdb.cli.stop.StoppedApp
import dev.cdb.cli.stop.VerifiedApp
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.client.samplePortFile
import dev.cdb.client.writePortFile
import dev.cdb.mcp.tools.cdb.RestartRequest
import dev.cdb.mcp.tools.cdb.ScaleSetting
import dev.cdb.mcp.tools.cdb.ToolAnswer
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
        val call = RestartCall(allAliveAppDirectory(home), store) { warn -> fakeTools(store, warn) }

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
        val call = RestartCall(allAliveAppDirectory(home), store) { warn -> fakeTools(store, warn) }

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
        val call = RestartCall(allAliveAppDirectory(home), store) { warn -> fakeTools(store, warn) }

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
        val call = RestartCall(allAliveAppDirectory(home), store) { warn -> fakeTools(store, warn) }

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
                    NEW_LAUNCH,
                    home,
                    home,
                    MAC_OS,
                )
            },
            warn = warn,
        )

    private fun launch(spec: LaunchSpec): LaunchResult {
        val running =
            RunningLaunch(spec.target, StartedLaunch(RunningProcess(), NEW_LAUNCH), logFile = null, tee = null)
        return LaunchResult.Ready(LaunchedApp(newApp, NEW_LAUNCH, logFile = null), emptyList(), running)
    }
}
