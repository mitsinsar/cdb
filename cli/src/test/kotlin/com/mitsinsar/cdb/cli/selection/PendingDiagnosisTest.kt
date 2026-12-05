package com.mitsinsar.cdb.cli.selection

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PendingDiagnosisTest {
    @Test
    fun `does not diagnose until its lines are read`() {
        var diagnoseCount = 0
        val pending =
            PendingDiagnosis {
                diagnoseCount += 1
                listOf(START_AN_APP)
            }

        pending.toString()

        assertEquals(0, diagnoseCount)
    }

    @Test
    fun `diagnoses once when its lines are read twice`() {
        var diagnoseCount = 0
        val pending =
            PendingDiagnosis {
                diagnoseCount += 1
                listOf(START_AN_APP)
            }

        repeat(2) { pending.lines }

        assertEquals(1, diagnoseCount)
    }

    @Test
    fun `equals another with the same lines`() {
        assertEquals(PendingDiagnosis { listOf(START_AN_APP) }, PendingDiagnosis { listOf(START_AN_APP) })
    }
}
