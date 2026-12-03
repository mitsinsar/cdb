package com.mitsinsar.cdb.agent.edt

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

private const val DEADLINE_NANOS = 0L

class EdtRunTest {
    @Test
    fun `refuses to commit when the run was abandoned`() {
        val run = EdtRun(DEADLINE_NANOS)
        run.tryAbandon()

        val isCommitted = run.tryCommit()

        assertFalse(isCommitted)
    }

    @Test
    fun `refuses to abandon when the run was committed`() {
        val run = EdtRun(DEADLINE_NANOS)
        run.tryCommit()

        val isAbandoned = run.tryAbandon()

        assertFalse(isAbandoned)
        assertFalse(run.isAbandoned)
    }
}
