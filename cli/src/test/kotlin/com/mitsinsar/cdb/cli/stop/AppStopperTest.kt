package com.mitsinsar.cdb.cli.stop

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.discovery.PortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val TIMEOUT_MS = 1_234L

class AppStopperTest {
    private val clock = FakeClock()
    private val removedPortFiles = mutableListOf<PortFile>()
    private val stopper = AppStopper({ clock.nowMs }, removedPortFiles::add)

    @Test
    fun `waits up to the timeout before giving up on a graceful stop`() {
        val process = FakeProcess(pid = 1, quitsOn = null, clock)

        val results = stopper.stopStarted(startedOf(process), StopPlan(StopMode.GRACEFUL_ONLY, TIMEOUT_MS))

        assertEquals(listOf(StopResult.StillRunning), results)
        assertEquals(listOf(TIMEOUT_MS), process.waitsMs)
        assertEquals(listOf(Signal.TERMINATE), process.signals)
    }

    @Test
    fun `shares the timeout between the processes it stops`() {
        val first = FakeProcess(pid = 1, quitsOn = null, clock)
        val second = FakeProcess(pid = 2, quitsOn = null, clock)

        stopper.stopStarted(startedOf(first, second), StopPlan(StopMode.GRACEFUL_ONLY, TIMEOUT_MS))

        assertEquals(listOf(TIMEOUT_MS), first.waitsMs)
        assertEquals(emptyList<Long>(), second.waitsMs)
    }

    @Test
    fun `reports a graceful stop when the process quits in time`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.TERMINATE, clock)

        val results = stopper.stopStarted(startedOf(process), StopPlan(StopMode.GRACEFUL_THEN_FORCED, TIMEOUT_MS))

        assertEquals(listOf(StopResult.Graceful), results)
        assertEquals(listOf(Signal.TERMINATE), process.signals)
    }

    @Test
    fun `forces a process that does not quit in time`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.FORCE, clock)

        val results = stopper.stopStarted(startedOf(process), StopPlan(StopMode.GRACEFUL_THEN_FORCED, TIMEOUT_MS))

        assertEquals(listOf(StopResult.Forced), results)
        assertEquals(listOf(Signal.TERMINATE, Signal.FORCE), process.signals)
    }

    @Test
    fun `reports a process that survives the forced stop as still running`() {
        val process = FakeProcess(pid = 1, quitsOn = null, clock)

        val results = stopper.stopStarted(startedOf(process), StopPlan(StopMode.GRACEFUL_THEN_FORCED, TIMEOUT_MS))

        assertEquals(listOf(StopResult.StillRunning), results)
        assertEquals(listOf(TIMEOUT_MS, FORCED_EXIT_GRACE_MS), process.waitsMs)
    }

    @Test
    fun `forces at once a process that cannot be asked to quit`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.FORCE, clock)

        val results =
            stopper.stopStarted(
                startedOf(TerminateOnlyProcess(process)),
                StopPlan(StopMode.GRACEFUL_THEN_FORCED, TIMEOUT_MS),
            )

        assertEquals(listOf(StopResult.Forced), results)
        assertEquals(listOf(FORCED_EXIT_GRACE_MS), process.waitsMs)
    }

    @Test
    fun `leaves running a process that cannot be asked to quit when forcing is not allowed`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.FORCE, clock)

        val results =
            stopper.stopStarted(
                startedOf(TerminateOnlyProcess(process)),
                StopPlan(StopMode.GRACEFUL_ONLY, TIMEOUT_MS),
            )

        assertEquals(listOf(StopResult.StillRunning), results)
        assertEquals(emptyList<Signal>(), process.signals)
    }

    @Test
    fun `skips the graceful step when forcing at once`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.FORCE, clock)

        val results = stopper.stopStarted(startedOf(process), StopPlan(StopMode.FORCED_ONLY, TIMEOUT_MS))

        assertEquals(listOf(StopResult.Forced), results)
        assertEquals(listOf(Signal.FORCE), process.signals)
    }

    @Test
    fun `removes the port file of a started app it had to force`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.FORCE, clock)
        val portFile = samplePortFile(pid = 1, name = "Notes")

        stopper.stopStarted(StartedProcesses(listOf(process), listOf(portFile)), gracefulThenForced)

        assertEquals(listOf(portFile), removedPortFiles)
    }

    @Test
    fun `leaves the port file of an app that quit when asked to its agent`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.TERMINATE, clock)
        val portFile = samplePortFile(pid = 1, name = "Notes")

        stopper.stopStarted(StartedProcesses(listOf(process), listOf(portFile)), gracefulThenForced)

        assertEquals(emptyList<PortFile>(), removedPortFiles)
    }

    @Test
    fun `removes the port file of a verified app it had to force`() {
        val process = FakeProcess(pid = 1, quitsOn = Signal.FORCE, clock)
        val portFile = samplePortFile(pid = 1, name = "Notes")

        stopper.stopVerified(listOf(VerifiedApp(portFile, process)), gracefulThenForced)

        assertEquals(listOf(portFile), removedPortFiles)
    }

    private val gracefulThenForced = StopPlan(StopMode.GRACEFUL_THEN_FORCED, TIMEOUT_MS)

    private fun startedOf(vararg processes: ProcessHandle): StartedProcesses =
        StartedProcesses(processes.toList(), emptyList())
}
