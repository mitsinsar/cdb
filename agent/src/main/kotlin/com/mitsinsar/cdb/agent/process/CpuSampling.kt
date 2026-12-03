package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.CpuSample
import com.mitsinsar.cdb.protocol.process.MIN_SAMPLE_WALL_NS
import java.time.Duration

internal const val CPU_SAMPLE_MS = 500L

private const val NANOS_PER_MILLI = 1_000_000L

internal class CpuSampler(
    private val cpuTimeNs: () -> Long?,
    private val nanoTime: () -> Long,
    private val sleep: (Long) -> Unit,
) {
    fun sample(): CpuSample {
        val cpuBefore = cpuTimeNs()
        val wallBefore = nanoTime()
        sleep(CPU_SAMPLE_MS)
        val cpuAfter = cpuTimeNs()
        val wallAfter = nanoTime()
        return CpuSample(
            totalMs = cpuAfter?.let { nanos -> nanos / NANOS_PER_MILLI },
            sampleCpuNs = cpuUsedBetween(cpuBefore, cpuAfter),
            sampleWallNs = maxOf(wallAfter - wallBefore, MIN_SAMPLE_WALL_NS),
        )
    }
}

internal fun processCpuTimeNs(): Long? =
    ProcessHandle
        .current()
        .info()
        .totalCpuDuration()
        .map(Duration::toNanos)
        .orElse(null)

private fun cpuUsedBetween(
    before: Long?,
    after: Long?,
): Long? {
    if (before == null || after == null) return null
    return (after - before).takeIf { used -> used >= 0 }
}
