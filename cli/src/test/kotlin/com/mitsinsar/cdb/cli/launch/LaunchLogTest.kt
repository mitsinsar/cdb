package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.assumePosixFileSystem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions

class LaunchLogTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `puts the default log under the cdb home named by the launch id`() {
        val logFile = defaultLogFile(home, "launch-1")

        assertEquals(home.resolve("logs").resolve("launch-1.log"), logFile)
    }

    @Test
    fun `creates the log file for the owner only`() {
        assumePosixFileSystem()
        val logFile = defaultLogFile(home, "launch-1")

        createLogFile(logFile)

        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(logFile)))
    }

    @Test
    fun `keeps the last lines of the log`() {
        val logFile = home.resolve("app.log")
        Files.writeString(logFile, (1..LOG_TAIL_LINES + 5).joinToString("\n", postfix = "\n") { line -> "line $line" })

        val tail = readLogTail(logFile)

        assertEquals((6..LOG_TAIL_LINES + 5).map { line -> "line $line" }, tail)
    }

    @Test
    fun `reads no tail from a missing log`() {
        val tail = readLogTail(home.resolve("missing.log"))

        assertEquals(emptyList<String>(), tail)
    }
}
