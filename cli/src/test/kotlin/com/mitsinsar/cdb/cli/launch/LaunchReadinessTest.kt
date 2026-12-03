package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.response.CommandResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val TIMEOUT_MS = 30_000L
private const val START_SCRIPT_EXIT = 0
private const val CRASH_EXIT = 2

class LaunchReadinessTest {
    private var nowMs = 1_000L
    private val first = samplePortFile(pid = 101, name = "Notes")
    private val second = samplePortFile(pid = 102, name = "Notes")
    private val uiNotStarted = CommandResult.InfoResult("0.2.0", windowCount = 0, isUiStarted = false)
    private val withWindow = CommandResult.InfoResult("0.2.0", windowCount = 1)

    @Test
    fun `is ready once the port file with the launch id appears`() {
        val readiness = readinessUntil(Until.AGENT)

        val state =
            readiness.check(
                ReadinessObservation(exitCode = null, jvms = listOf(LaunchedJvm(first, info = null))),
            )

        assertEquals(ReadinessState.Ready(first, others = emptyList()), state)
    }

    @Test
    fun `waits for a window before calling the app ready`() {
        val readiness = readinessUntil(Until.WINDOW)

        val state =
            readiness.check(
                ReadinessObservation(exitCode = null, jvms = listOf(LaunchedJvm(first, uiNotStarted))),
            )

        assertEquals(ReadinessState.WaitingFor(LaunchStage.UI_STARTED), state)
    }

    @Test
    fun `fails early on a non-zero exit`() {
        val readiness = readinessUntil(Until.WINDOW)

        val state = readiness.check(ReadinessObservation(exitCode = CRASH_EXIT, jvms = emptyList()))

        assertEquals(ReadinessState.FailedEarly(CRASH_EXIT), state)
    }

    @Test
    fun `keeps waiting after a zero exit from a start script`() {
        val readiness = readinessUntil(Until.WINDOW)

        val state = readiness.check(ReadinessObservation(exitCode = START_SCRIPT_EXIT, jvms = emptyList()))

        assertEquals(ReadinessState.WaitingFor(LaunchStage.AGENT_UP), state)
    }

    @Test
    fun `times out naming the stage reached`() {
        val readiness = readinessUntil(Until.WINDOW)
        nowMs += TIMEOUT_MS

        val state =
            readiness.check(
                ReadinessObservation(exitCode = null, jvms = listOf(LaunchedJvm(first, uiNotStarted))),
            )

        assertEquals(ReadinessState.TimedOut(LaunchStage.AGENT_UP, hasExitedCleanly = false), state)
    }

    @Test
    fun `marks a timeout after a zero exit with no app as a clean exit`() {
        val readiness = readinessUntil(Until.WINDOW)
        nowMs += TIMEOUT_MS

        val state = readiness.check(ReadinessObservation(exitCode = START_SCRIPT_EXIT, jvms = emptyList()))

        assertEquals(ReadinessState.TimedOut(LaunchStage.PROCESS_STARTED, hasExitedCleanly = true), state)
    }

    @Test
    fun `picks the first jvm with a window when several share the launch id`() {
        val readiness = readinessUntil(Until.WINDOW)
        val jvms = listOf(LaunchedJvm(first, uiNotStarted), LaunchedJvm(second, withWindow))

        val state = readiness.check(ReadinessObservation(exitCode = null, jvms = jvms))

        assertEquals(ReadinessState.Ready(second, others = listOf(first)), state)
    }

    @Test
    fun `reports the ui as started while no window has opened`() {
        val readiness = readinessUntil(Until.WINDOW)
        val uiWithoutWindow = CommandResult.InfoResult("0.2.0", windowCount = 0)

        val state =
            readiness.check(ReadinessObservation(exitCode = null, jvms = listOf(LaunchedJvm(first, uiWithoutWindow))))

        assertEquals(ReadinessState.WaitingFor(LaunchStage.WINDOW_SHOWN), state)
    }

    private fun readinessUntil(until: Until): LaunchReadiness = LaunchReadiness(until, TIMEOUT_MS) { nowMs }
}
