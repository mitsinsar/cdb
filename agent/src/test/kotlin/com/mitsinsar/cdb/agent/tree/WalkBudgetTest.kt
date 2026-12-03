package com.mitsinsar.cdb.agent.tree

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

private const val ANSWER_DEADLINE_NANOS = 10_000_000_000L
private const val WALK_START_NANOS = 1_000_000_000L
private val answerMarginNanos = TimeUnit.MILLISECONDS.toNanos(ANSWER_MARGIN_MS)
private val edtWalkCapNanos = TimeUnit.MILLISECONDS.toNanos(MAX_EDT_WALK_MS)

class WalkBudgetTest {
    @Test
    fun `is spent once only the answer margin is left before the answer deadline`() {
        val budget = WalkBudget.endingBefore(ANSWER_DEADLINE_NANOS) { ANSWER_DEADLINE_NANOS - answerMarginNanos }

        assertTrue(budget.isSpent())
    }

    @Test
    fun `is not spent while more than the answer margin is left`() {
        val budget = WalkBudget.endingBefore(ANSWER_DEADLINE_NANOS) { ANSWER_DEADLINE_NANOS - answerMarginNanos - 1 }

        assertFalse(budget.isSpent())
    }

    @Test
    fun `is spent once the walk has held the UI thread for its cap when the answer deadline is far`() {
        val clock = SettableClock(WALK_START_NANOS)
        val budget = WalkBudget.endingBefore(ANSWER_DEADLINE_NANOS, clock::now)

        clock.nanos = WALK_START_NANOS + edtWalkCapNanos

        assertTrue(budget.isSpent())
    }

    @Test
    fun `is not spent before the walk has held the UI thread for its cap`() {
        val clock = SettableClock(WALK_START_NANOS)
        val budget = WalkBudget.endingBefore(ANSWER_DEADLINE_NANOS, clock::now)

        clock.nanos = WALK_START_NANOS + edtWalkCapNanos - 1

        assertFalse(budget.isSpent())
    }

    private class SettableClock(
        var nanos: Long,
    ) {
        fun now(): Long = nanos
    }
}
