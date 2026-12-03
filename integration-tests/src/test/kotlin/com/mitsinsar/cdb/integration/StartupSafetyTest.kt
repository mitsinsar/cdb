@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Files
import java.nio.file.Path

private const val UI_DELAY_PROPERTY = "cdb.sample.uiDelayMs"
private const val UI_DELAY_MS = "3000"
private const val LAUNCH_ID_PROPERTY = "cdb.launchId"
private const val LAUNCH_ID = "launch-under-test"
private const val CLASS_LOAD_LOGGING = "-verbose:class"
private const val CLASS_LOAD_TAG = "[class,load] "
private val desktopPackagePrefixes =
    listOf("java.awt.", "sun.awt.", "javax.swing.", "javax.accessibility.", "sun.java2d.", "sun.lwawt.")
private const val SAMPLE_UI_CLASS = "com.mitsinsar.cdb.sample.SampleUiKt"
private const val BUTTON_NAME = "Increment"
private val noWindowAnswer =
    ClientResult.Answered(Response.Outcome.Failure(AgentError.NotFound(emptyList(), MissingSubject.WINDOW)))
private const val WAIT_BEFORE_UI_START_MS = 500L
private const val WAIT_TIMEOUT_MESSAGE = "Timed out after 0.5s waiting for \"$BUTTON_NAME\" to appear"
private val waitTimeoutBeforeUiStart =
    ClientResult.Answered(Response.Outcome.Failure(AgentError.Timeout(WAIT_TIMEOUT_MESSAGE, isWaitExpired = true)))
private val emptyWindowListBeforeUiStart =
    ClientResult.Answered(Response.Outcome.Success(CommandResult.WindowList(emptyList())))
private val windowAnswersBeforeUiStart =
    listOf(
        ClientResult.Answered(
            Response.Outcome.Success(CommandResult.TreeResult(emptyList(), hasTestTags = false, isComplete = true)),
        ),
        noWindowAnswer,
        noWindowAnswer,
        waitTimeoutBeforeUiStart,
    )

class StartupSafetyTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers info without starting the ui while the app is still starting`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val info = startDelayed(sample, cdbHome).use(::readInfo)

        assertFalse(info.isUiStarted, "Info during the start-up delay: $info")
        assertEquals(0, info.windowCount)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers dump tap screenshot and wait without a window while the app is still starting`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answers = startDelayed(sample, cdbHome).use(::sendWindowCommands)

        assertEquals(windowAnswersBeforeUiStart, answers)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers an empty window list before the ui starts`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val answer = startDelayed(sample, cdbHome).use { app -> app.client.send(Command.ListWindows) }

        assertEquals(emptyWindowListBeforeUiStart, answer)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `answers process info before the ui starts`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (report, infoAfter) =
            startDelayed(sample, cdbHome).use { app ->
                readProcessReport(app, Command.ProcessInfo(withThreads = false)) to readInfo(app)
            }

        assertFalse(infoAfter.isUiStarted, "The process report did not arrive during the delay")
        assertTrue(report.threads.live >= 1, "Threads: ${report.threads}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `loads no awt class before the app does`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val startup =
            startDelayed(sample, cdbHome).use { app ->
                val infoDuringDelay = readInfo(app)
                val windowAnswersDuringDelay = sendWindowCommands(app)
                readProcessReport(app, Command.ProcessInfo(withThreads = true))
                app.awaitReady()
                StartupRun(infoDuringDelay, windowAnswersDuringDelay, readClassLoads(app.stdoutFile))
            }

        assertFalse(startup.infoDuringDelay.isUiStarted, "Info did not arrive during the delay")
        assertEquals(windowAnswersBeforeUiStart, startup.windowAnswersDuringDelay, "Commands arrived after the delay")
        val classLoads = startup.classLoads
        val sampleUiLoad = classLoads.indexOfFirst { line -> line.startsWith(SAMPLE_UI_CLASS + " ") }
        assertTrue(sampleUiLoad >= 0, "The class-load log has no $SAMPLE_UI_CLASS")
        val desktopLoadsBeforeApp = classLoads.take(sampleUiLoad).filter(::isDesktopClass)
        assertEquals(emptyList<String>(), desktopLoadsBeforeApp)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `reports the ui started once the window shows`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val info =
            startDelayed(sample, cdbHome).use { app ->
                app.awaitReady()
                readInfo(app)
            }

        assertTrue(info.isUiStarted, "Info after the window showed: $info")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `writes the launch id into the port file`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val options = SampleAppOptions(systemProperties = mapOf(LAUNCH_ID_PROPERTY to LAUNCH_ID))

        val launchId = SampleAppProcess.start(sample, cdbHome, options).use { app -> app.portFile.launchId }

        assertEquals(LAUNCH_ID, launchId)
    }

    private fun startDelayed(
        sample: SampleAppBuild,
        cdbHome: Path,
    ): SampleAppProcess {
        val options =
            SampleAppOptions(
                systemProperties = mapOf(UI_DELAY_PROPERTY to UI_DELAY_MS),
                jvmArguments = listOf(CLASS_LOAD_LOGGING),
            )
        return SampleAppProcess.start(sample, cdbHome, options)
    }

    private fun sendWindowCommands(app: SampleAppProcess): List<ClientResult> {
        val tap = Command.Tap(byText(BUTTON_NAME), window = null)
        val wait = waitFor(WaitCondition.Appears(byText(BUTTON_NAME)), WaitOptions(timeoutMs = WAIT_BEFORE_UI_START_MS))
        return listOf(Command.Dump(window = null), tap, Command.Screenshot(window = null), wait).map(app.client::send)
    }

    private fun readInfo(app: SampleAppProcess): CommandResult.InfoResult = successOf(app.client.send(Command.Info))

    private fun readProcessReport(
        app: SampleAppProcess,
        command: Command.ProcessInfo,
    ): CommandResult.ProcessReport = successOf(app.client.send(command))

    private inline fun <reified T : CommandResult> successOf(result: ClientResult): T {
        val outcome = (result as? ClientResult.Answered)?.outcome
        val answer = (outcome as? Response.Outcome.Success)?.result as? T
        return checkNotNull(answer) { "Expected ${T::class.simpleName}, got $result" }
    }

    private fun isDesktopClass(classLoad: String): Boolean =
        desktopPackagePrefixes.any { prefix -> classLoad.startsWith(prefix) }

    private fun readClassLoads(logFile: Path): List<String> =
        Files
            .readAllLines(logFile)
            .filter { line -> line.contains(CLASS_LOAD_TAG) }
            .map { line -> line.substringAfter(CLASS_LOAD_TAG) }

    private data class StartupRun(
        val infoDuringDelay: CommandResult.InfoResult,
        val windowAnswersDuringDelay: List<ClientResult>,
        val classLoads: List<String>,
    )
}
