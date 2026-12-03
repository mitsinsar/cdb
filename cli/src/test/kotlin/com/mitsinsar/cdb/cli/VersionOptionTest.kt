package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.client.allAliveAppDirectory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class VersionOptionTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `prints cdb and its version`() {
        val command = cdbCommand(allAliveAppDirectory(home))

        val result = command.test(listOf("--version")) { argv -> command.parseWithExitCodes(argv) }

        assertEquals("cdb ${cliVersion()}\n", result.stdout)
    }
}
