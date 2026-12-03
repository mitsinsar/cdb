package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.wait.RecomposerRead
import com.mitsinsar.cdb.agent.wait.RecomposerState
import com.mitsinsar.cdb.protocol.request.LONGEST_STEP_SETTLE_MS
import java.util.concurrent.TimeUnit

private const val RECOMPOSITION_POLL_MS = 5L
private val recompositionPollNanos = TimeUnit.MILLISECONDS.toNanos(RECOMPOSITION_POLL_MS)

internal sealed interface RecompositionMark {
    data class Counted(
        val changeCount: Long,
    ) : RecompositionMark

    data object Unreadable : RecompositionMark
}

// Compose Desktop 1.5 applies a selection change to a text field only when it next recomposes, so a key sent before
// that acts on the old selection: select all, then backspace, deletes one character. Waiting until the recomposer has
// applied a change and has no work left gives each key the state a person's next keystroke would see. A change count
// alone is not enough: a focus animation still running from a click recomposes before the selection is applied.
internal class RecompositionWait(
    private val recomposerState: RecomposerState,
    private val nanoTime: () -> Long,
    private val sleepNanos: (Long) -> Unit,
) {
    fun mark(): RecompositionMark =
        when (val read = recomposerState.read()) {
            is RecomposerRead.Read -> RecompositionMark.Counted(read.reading.changeCount)
            else -> RecompositionMark.Unreadable
        }

    fun awaitRecompositionSince(mark: RecompositionMark) {
        if (mark !is RecompositionMark.Counted) return
        val deadline = nanoTime() + TimeUnit.MILLISECONDS.toNanos(LONGEST_STEP_SETTLE_MS)
        while (nanoTime() < deadline && !hasRecomposedSince(mark)) {
            sleepNanos(recompositionPollNanos)
        }
    }

    private fun hasRecomposedSince(mark: RecompositionMark.Counted): Boolean {
        val read = recomposerState.read() as? RecomposerRead.Read ?: return true
        return read.reading.changeCount > mark.changeCount && read.reading.isIdle
    }
}
