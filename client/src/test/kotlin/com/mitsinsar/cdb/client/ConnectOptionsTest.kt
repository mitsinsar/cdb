package com.mitsinsar.cdb.client

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Duration

class ConnectOptionsTest {
    private val home = Path.of("/tmp/cdb-home")
    private val timeout = Duration.ofSeconds(30)

    @Test
    fun `keeps the home when only the timeout is set`() {
        val options = ConnectOptions().withHome(home).withTimeout(timeout)

        assertEquals(listOf(home, timeout), listOf(options.home, options.timeout))
    }

    @Test
    fun `keeps the timeout when only the home is set`() {
        val options = ConnectOptions().withTimeout(timeout).withHome(home)

        assertEquals(listOf(home, timeout), listOf(options.home, options.timeout))
    }
}
