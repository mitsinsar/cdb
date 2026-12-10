package com.mitsinsar.cdb.cli.kill

import com.mitsinsar.cdb.cli.stop.FakeClock
import com.mitsinsar.cdb.cli.stop.FakeProcess
import com.mitsinsar.cdb.cli.stop.StopMode
import com.mitsinsar.cdb.cli.stop.StopPlan
import com.mitsinsar.cdb.cli.stop.TerminateOnlyProcess
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val GRACE_MS = 5_000L

class WindowsStopPlanTest {
    private val clock = FakeClock()

    @Test
    fun `forces at once processes that cannot be asked to quit`() {
        val processes = listOf(TerminateOnlyProcess(FakeProcess(pid = 1, quitsOn = null, clock)))

        val plan = planFor(processes, StopPlan(StopMode.GRACEFUL_THEN_FORCED, GRACE_MS))

        assertEquals(StopPlan(StopMode.FORCED_ONLY, GRACE_MS), plan)
    }

    @Test
    fun `keeps the plan for processes that can be asked to quit`() {
        val processes = listOf(FakeProcess(pid = 1, quitsOn = null, clock))

        val plan = planFor(processes, StopPlan(StopMode.GRACEFUL_THEN_FORCED, GRACE_MS))

        assertEquals(StopPlan(StopMode.GRACEFUL_THEN_FORCED, GRACE_MS), plan)
    }

    @Test
    fun `keeps asking only when forcing is not allowed`() {
        val processes = listOf(TerminateOnlyProcess(FakeProcess(pid = 1, quitsOn = null, clock)))

        val plan = planFor(processes, StopPlan(StopMode.GRACEFUL_ONLY, GRACE_MS))

        assertEquals(StopPlan(StopMode.GRACEFUL_ONLY, GRACE_MS), plan)
    }
}
