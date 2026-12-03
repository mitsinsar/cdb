package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.process.CpuSample
import com.mitsinsar.cdb.protocol.process.ThreadSnapshot
import com.mitsinsar.cdb.protocol.response.CommandResult
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

private const val EVENT_THREAD_NAME_PREFIX = "AWT-EventQueue-"
private const val PERCENT_DECIMALS = 1
private const val PERCENT_PER_PROCESSOR = 100.0
private const val NANOS_PER_MILLI = 1_000_000.0

internal data class ProcessView(
    val app: PortFile,
    val report: CommandResult.ProcessReport,
    val startedAt: String,
    val recentPercent: Double?,
    val sampleMs: Long,
    val threads: List<ThreadLine>?,
)

internal data class ThreadLine(
    val snapshot: ThreadSnapshot,
    val isEventThread: Boolean,
)

internal fun processViewOf(
    app: PortFile,
    report: CommandResult.ProcessReport,
): ProcessView =
    ProcessView(
        app = app,
        report = report,
        startedAt = utcInstantOf(report.runtime.startTimeMs),
        recentPercent = recentPercentOf(report.cpu),
        sampleMs = (report.cpu.sampleWallNs / NANOS_PER_MILLI).roundToLong(),
        threads = report.threadDump?.let(::threadLinesOf),
    )

private fun utcInstantOf(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).truncatedTo(ChronoUnit.SECONDS).toString()

private fun recentPercentOf(cpu: CpuSample): Double? {
    val sampleCpuNs = cpu.sampleCpuNs ?: return null
    val percent = sampleCpuNs * PERCENT_PER_PROCESSOR / cpu.sampleWallNs
    return BigDecimal(percent).setScale(PERCENT_DECIMALS, RoundingMode.HALF_UP).toDouble()
}

private fun threadLinesOf(dump: List<ThreadSnapshot>): List<ThreadLine> {
    val lines = dump.map { snapshot -> ThreadLine(snapshot, snapshot.name.startsWith(EVENT_THREAD_NAME_PREFIX)) }
    val (eventThreads, otherThreads) = lines.partition { line -> line.isEventThread }
    return eventThreads + otherThreads
}
