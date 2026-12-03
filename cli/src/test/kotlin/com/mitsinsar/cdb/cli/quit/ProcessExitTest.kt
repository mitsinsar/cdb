package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.attach.SleepingJvmProcess
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val SHORT_WAIT_MS = 100L

class ProcessExitTest {
    @Test
    fun `reports an exit when no process has the pid`() {
        assertTrue(awaitProcessExit(Long.MAX_VALUE, SHORT_WAIT_MS))
    }

    @Test
    fun `reports no exit when the process outlives the timeout`() {
        SleepingJvmProcess.start().use { sleeping ->
            assertFalse(awaitProcessExit(sleeping.pid, SHORT_WAIT_MS))
        }
    }
}
