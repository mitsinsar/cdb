package dev.cdb.agent.tree

import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.TimeUnit
import javax.accessibility.AccessibleContext

internal const val MAX_TREE_NODES = 20_000

internal const val ANSWER_MARGIN_MS = 500L

internal const val MAX_EDT_WALK_MS = 500L

internal class WalkBudget private constructor(
    private val deadlineNanos: Long,
    private val nanoTime: () -> Long,
) {
    private val visited: MutableSet<AccessibleContext> = Collections.newSetFromMap(IdentityHashMap())

    fun isSpent(): Boolean = visited.size >= MAX_TREE_NODES || nanoTime() - deadlineNanos >= 0

    fun canVisit(context: AccessibleContext): Boolean = !isSpent() && context !in visited

    fun markVisited(context: AccessibleContext) {
        visited.add(context)
    }

    companion object {
        fun endingBefore(
            answerDeadlineNanos: Long,
            nanoTime: () -> Long,
        ): WalkBudget {
            val startNanos = nanoTime()
            val untilAnswerMargin = answerDeadlineNanos - TimeUnit.MILLISECONDS.toNanos(ANSWER_MARGIN_MS) - startNanos
            val walkNanos = minOf(TimeUnit.MILLISECONDS.toNanos(MAX_EDT_WALK_MS), untilAnswerMargin)
            return WalkBudget(startNanos + walkNanos, nanoTime)
        }
    }
}
