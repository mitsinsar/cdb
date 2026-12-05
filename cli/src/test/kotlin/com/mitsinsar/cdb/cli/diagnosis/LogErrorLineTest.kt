package com.mitsinsar.cdb.cli.diagnosis

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class LogErrorLineTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun `picks the last line with an exception an error or a missing instrument module`() {
        val log =
            listOf(
                "Starting",
                "Exception in thread \"main\" java.lang.IllegalStateException: first",
                "Error: occurred during initialization of boot layer",
                "java.lang.module.FindException: Module java.instrument not found",
                "no java.instrument in java.library.path",
                "Bye",
            ).joinToString("\n")

        assertEquals("no java.instrument in java.library.path", lastErrorLine(log))
    }

    @Test
    fun `reads the error line from a log file`() {
        val log = folder.resolve("app.log")
        Files.writeString(log, "Starting\nError: could not find the main class\n")

        assertEquals("Error: could not find the main class", lastErrorLineIn(log))
    }

    @Test
    fun `looks only at the end of a long log`() {
        val log = folder.resolve("app.log")
        Files.writeString(log, "Exception: too early to read\n${"x".repeat(LOG_TAIL_BYTES)}\nDone\n")

        assertEquals(null, lastErrorLineIn(log))
    }

    @Test
    fun `reads no error line from a missing log`() {
        assertEquals(null, lastErrorLineIn(folder.resolve("missing.log")))
    }
}
