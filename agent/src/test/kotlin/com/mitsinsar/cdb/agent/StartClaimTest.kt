package com.mitsinsar.cdb.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StartClaimTest {
    @Test
    fun `lets only the first caller claim`() {
        val claim = StartClaim()

        val results = listOf(claim.claim(), claim.claim())

        assertEquals(listOf(true, false), results)
    }

    @Test
    fun `can be claimed again after a release`() {
        val claim = StartClaim()
        claim.claim()

        claim.release()

        assertEquals(true, claim.claim())
    }
}
