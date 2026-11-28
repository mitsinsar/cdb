package dev.cdb.agent.tree

import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.TimeUnit
import javax.accessibility.AccessibleContext

internal const val MAX_TREE_NODES = 20_000

internal data class WalkLimits(
    val timeoutMs: Long,
    val nanoTime: () -> Long,
)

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
        fun start(limits: WalkLimits): WalkBudget {
            val deadlineNanos = limits.nanoTime() + TimeUnit.MILLISECONDS.toNanos(limits.timeoutMs)
            return WalkBudget(deadlineNanos, limits.nanoTime)
        }
    }
}
