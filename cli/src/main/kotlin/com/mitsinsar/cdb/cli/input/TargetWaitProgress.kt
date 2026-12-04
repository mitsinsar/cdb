package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.CliktCommand
import com.mitsinsar.cdb.cli.MILLIS_PER_SECOND
import com.mitsinsar.cdb.cli.WaitText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.cli.progress.ProgressHost
import com.mitsinsar.cdb.cli.progress.SystemProgressHost
import com.mitsinsar.cdb.cli.progress.WaitEnvironment
import com.mitsinsar.cdb.cli.progress.WaitProgress
import com.mitsinsar.cdb.cli.text.joinedWithAnd

private const val LONGEST_UNSHOWN_WAIT_MS = MILLIS_PER_SECOND
private const val NO_LINE = ""

internal class TargetWaitProgress(
    private val isStderrTerminal: Boolean,
    private val host: ProgressHost,
    private val write: (String) -> Unit,
) {
    fun <T> showWhile(
        targets: List<TargetDraft>,
        waitMs: Long,
        work: () -> T,
    ): T {
        if (!isStderrTerminal || targets.isEmpty() || waitMs <= LONGEST_UNSHOWN_WAIT_MS) return work()
        val awaited = joinedWithAnd(targets.map(::draftedElement))
        val line = { elapsedMs: Long -> waitingLine(awaited, elapsedMs, waitMs) }
        return WaitProgress(line, write, host).showWhile(work)
    }
}

private fun waitingLine(
    awaited: String,
    elapsedMs: Long,
    waitMs: Long,
): String {
    if (elapsedMs > waitMs) return NO_LINE
    return WaitText.progress(awaited, elapsedMs / MILLIS_PER_SECOND)
}

internal fun CliktCommand.targetWaitProgress(environment: WaitEnvironment): TargetWaitProgress =
    TargetWaitProgress(environment.isStderrTerminal, SystemProgressHost(environment.clock)) { text ->
        echo(text, trailingNewline = false, err = true)
    }
