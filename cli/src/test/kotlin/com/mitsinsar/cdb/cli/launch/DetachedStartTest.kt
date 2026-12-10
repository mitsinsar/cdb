package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Path

private const val MAC_OS = "Mac OS X"

class DetachedStartTest {
    private val nohup = Path.of("/usr/bin", "nohup")

    @Test
    fun `finds nohup in the first folder on the path that has it`() {
        val path = listOf("/opt/empty", "/usr/bin", "/bin").joinToString(File.pathSeparator)

        val guard =
            hangupGuardFor(MAC_OS, mapOf("PATH" to path)) { candidate ->
                candidate.parent !=
                    Path.of("/opt/empty")
            }

        assertEquals(HangupGuard.Nohup(nohup), guard)
    }

    @Test
    fun `finds no nohup without a path`() {
        val guard = hangupGuardFor(MAC_OS, emptyMap()) { _ -> true }

        assertEquals(HangupGuard.Missing, guard)
    }

    @Test
    fun `needs no nohup on windows`() {
        val guard = hangupGuardFor("Windows 11", mapOf("PATH" to "C:\\tools")) { _ -> true }

        assertEquals(HangupGuard.NotNeeded, guard)
    }

    @Test
    fun `starts the command through nohup when there is one`() {
        val command = detachedCommand(listOf("java", "-jar", "a.jar"), HangupGuard.Nohup(nohup))

        assertEquals(listOf(nohup.toString(), "java", "-jar", "a.jar"), command)
    }

    @Test
    fun `starts the command directly without nohup`() {
        val command = detachedCommand(listOf("java", "-jar", "a.jar"), HangupGuard.Missing)

        assertEquals(listOf("java", "-jar", "a.jar"), command)
    }
}
