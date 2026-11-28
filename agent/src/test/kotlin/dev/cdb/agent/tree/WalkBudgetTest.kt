package dev.cdb.agent.tree

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

private const val ANSWER_DEADLINE_NANOS = 10_000_000_000L
private val answerMarginNanos = TimeUnit.MILLISECONDS.toNanos(ANSWER_MARGIN_MS)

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
}
