package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.protocol.codec.wireName
import com.mitsinsar.cdb.protocol.process.ThreadSnapshot
import com.mitsinsar.cdb.protocol.process.ThreadState

internal fun threadDumpText(threads: List<ThreadLine>): String = threads.flatMap(::threadBlock).joinToString("\n")

private fun threadBlock(line: ThreadLine): List<String> {
    val frames = line.snapshot.frames.map { frame -> "${InfoText.FRAME_PREFIX}$frame" }
    return listOf(headText(line)) + frames + stackCutLines(line.snapshot)
}

private fun stackCutLines(snapshot: ThreadSnapshot): List<String> =
    if (snapshot.isStackCut) listOf(InfoText.STACK_CUT) else emptyList()

private fun headText(line: ThreadLine): String {
    val name = quoted(line.snapshot.name)
    val state = stateText(line.snapshot)
    val mark = markOf(line) ?: return "$name $state"
    return "$name $mark, $state"
}

private fun stateText(snapshot: ThreadSnapshot): String =
    listOfNotNull(
        stateWords(snapshot.state),
        snapshot.lock?.let { lock -> "${InfoText.ON_LOCK} $lock" },
        snapshot.lockOwner?.let { owner -> "${InfoText.OWNED_BY} ${quoted(owner)}" },
    ).joinToString(" ")

private fun stateWords(state: ThreadState): String = state.wireName().replace('_', ' ')

private fun markOf(line: ThreadLine): String? {
    if (line.isEventThread) return InfoText.EVENT_THREAD_MARK
    if (line.snapshot.isDaemon) return InfoText.DAEMON_MARK
    return null
}
