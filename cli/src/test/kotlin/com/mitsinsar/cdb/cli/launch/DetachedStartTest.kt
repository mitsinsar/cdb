package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Path

class DetachedStartTest {
    private val nohup = Path.of("/usr/bin", "nohup")

    @Test
    fun `finds nohup in the first folder on the path that has it`() {
        val path = listOf("/opt/empty", "/usr/bin", "/bin").joinToString(File.pathSeparator)

        val found = findNohup(mapOf("PATH" to path)) { candidate -> candidate.parent != Path.of("/opt/empty") }

        assertEquals(nohup, found)
    }

    @Test
    fun `finds no nohup without a path`() {
        val found = findNohup(emptyMap()) { _ -> true }

        assertNull(found)
    }

    @Test
    fun `starts the command through nohup when there is one`() {
        val command = detachedCommand(listOf("java", "-jar", "a.jar"), nohup)

        assertEquals(listOf(nohup.toString(), "java", "-jar", "a.jar"), command)
    }

    @Test
    fun `starts the command directly without nohup`() {
        val command = detachedCommand(listOf("java", "-jar", "a.jar"), nohup = null)

        assertEquals(listOf("java", "-jar", "a.jar"), command)
    }
}
