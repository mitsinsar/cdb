package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.text.alignedLines
import com.mitsinsar.cdb.cli.text.byteSizeText
import com.mitsinsar.cdb.protocol.process.MemoryUse
import java.util.Locale

private const val PERCENT_FORMAT = "%.1f%%"

internal object InfoPrinter {
    fun text(view: ProcessView): String {
        val summary = alignedLines(summaryRows(view)).joinToString("\n")
        val threads = view.threads ?: return summary
        return "$summary\n\n${threadDumpText(threads)}"
    }
}

private fun summaryRows(view: ProcessView): List<List<String>> {
    val report = view.report
    return listOf(
        listOf(InfoText.APP_LABEL, InfoText.appLine(view.app)),
        listOf(InfoText.UPTIME_LABEL, uptimeText(view)),
        listOf(InfoText.JAVA_LABEL, InfoText.javaLine(report.runtime)),
        listOf(InfoText.SYSTEM_LABEL, InfoText.systemLine(report.runtime)),
        listOf(InfoText.COMPOSE_LABEL, InfoText.composeLine(report.compose)),
        listOf(InfoText.HEAP_LABEL, memoryText(report.memory.heap)),
        listOf(InfoText.NON_HEAP_LABEL, memoryText(report.memory.nonHeap)),
        listOf(InfoText.THREADS_LABEL, InfoText.threadsLine(report.threads)),
        listOf(InfoText.CPU_LABEL, cpuText(view)),
    )
}

private fun uptimeText(view: ProcessView): String =
    InfoText.uptimeLine(DurationText.uptime(view.report.runtime.uptimeMs), view.startedAt)

private fun memoryText(use: MemoryUse): String {
    val max = use.maxBytes?.let { maxBytes -> InfoText.maxText(byteSizeText(maxBytes)) } ?: InfoText.NO_MAX
    return InfoText.memoryLine(byteSizeText(use.usedBytes), byteSizeText(use.committedBytes), max)
}

private fun cpuText(view: ProcessView): String {
    val recentShare = view.recentPercent?.let(::percentText)
    val totalMs = view.report.cpu.totalMs
    val total = totalMs?.let(DurationText::elapsed)
    return InfoText.cpuLine(InfoText.known(recentShare), DurationText.elapsed(view.sampleMs), InfoText.known(total))
}

private fun percentText(percent: Double): String = String.format(Locale.ROOT, PERCENT_FORMAT, percent)
