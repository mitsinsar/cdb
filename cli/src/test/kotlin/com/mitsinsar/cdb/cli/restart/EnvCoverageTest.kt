package com.mitsinsar.cdb.cli.restart

import com.mitsinsar.cdb.cli.launchrecord.sampleArguments
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EnvCoverageTest {
    private val record = sampleRecord().copy(launch = sampleArguments(envKeys = listOf("API_URL", "DEBUG")))

    @Test
    fun `accepts the values of every recorded key`() {
        val given = mapOf("API_URL" to "http://localhost", "DEBUG" to "1")

        assertEquals(EnvCheck.Covered(given), checkEnv(record, given))
    }

    @Test
    fun `lists the keys still missing`() {
        assertEquals(EnvCheck.Missing(listOf("DEBUG")), checkEnv(record, mapOf("API_URL" to "http://localhost")))
    }

    @Test
    fun `lists keys the launch did not have`() {
        val given = mapOf("API_URL" to "x", "DEBUG" to "1", "FOO" to "2")

        assertEquals(EnvCheck.Unexpected(listOf("FOO")), checkEnv(record, given))
    }

    @Test
    fun `needs nothing for a launch without env`() {
        assertEquals(EnvCheck.Covered(emptyMap()), checkEnv(sampleRecord(), emptyMap()))
    }
}
