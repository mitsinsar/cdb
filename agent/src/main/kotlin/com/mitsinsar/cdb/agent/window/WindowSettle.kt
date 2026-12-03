package com.mitsinsar.cdb.agent.window

import com.mitsinsar.cdb.agent.input.RecompositionWait

internal interface WindowSettle {
    fun <T> awaitAfter(change: () -> T): T
}

internal class RecompositionSettle(
    private val recompositionWait: Lazy<RecompositionWait>,
) : WindowSettle {
    override fun <T> awaitAfter(change: () -> T): T {
        val mark = recompositionWait.value.mark()
        val result = change()
        recompositionWait.value.awaitRecompositionSince(mark)
        return result
    }
}
