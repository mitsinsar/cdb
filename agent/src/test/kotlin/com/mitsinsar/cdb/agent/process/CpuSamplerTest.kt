package com.mitsinsar.cdb.agent.process

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

private class FakeClock(
    private val cpuReadings: List<Long?>,
    private val wallReadings: List<Long>,
) {
    private var cpuIndex = 0
    private var wallIndex = 0
    val sleeps = mutableListOf<Long>()

    fun sampler(): CpuSampler =
        CpuSampler(
            cpuTimeNs = { cpuReadings[cpuIndex++] },
            nanoTime = { wallReadings[wallIndex++] },
            sleep = { milliseconds -> sleeps += milliseconds },
        )
}

class CpuSamplerTest {
    @Test
    fun `measures the cpu time used during the sample`() {
        val clock = FakeClock(listOf(1_000_000_000L, 1_015_500_000L), listOf(0L, 500_210_000L))

        val sample = clock.sampler().sample()

        assertEquals(15_500_000L, sample.sampleCpuNs)
        assertEquals(500_210_000L, sample.sampleWallNs)
    }

    @Test
    fun `sleeps for the sample length`() {
        val clock = FakeClock(listOf(0L, 0L), listOf(0L, 1L))

        clock.sampler().sample()

        assertEquals(listOf(CPU_SAMPLE_MS), clock.sleeps)
    }

    @Test
    fun `leaves the sample out when the platform gives no cpu time`() {
        val clock = FakeClock(listOf(null, null), listOf(0L, 500_000_000L))

        val sample = clock.sampler().sample()

        assertNull(sample.sampleCpuNs)
        assertNull(sample.totalMs)
    }

    @Test
    fun `leaves the sample out when the cpu time goes backwards`() {
        val clock = FakeClock(listOf(2_000_000L, 1_000_000L), listOf(0L, 500_000_000L))

        val sample = clock.sampler().sample()

        assertNull(sample.sampleCpuNs)
    }

    @Test
    fun `reports the total cpu time in milliseconds`() {
        val clock = FakeClock(listOf(18_000_000_000L, 18_200_400_000L), listOf(0L, 500_000_000L))

        val sample = clock.sampler().sample()

        assertEquals(18_200L, sample.totalMs)
    }

    @Test
    fun `keeps the wall time at least one nanosecond when the clock does not move`() {
        val clock = FakeClock(listOf(0L, 0L), listOf(7L, 7L))

        val sample = clock.sampler().sample()

        assertEquals(1L, sample.sampleWallNs)
    }
}
