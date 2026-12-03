package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class PluginJarLocatorTest {
    @TempDir
    lateinit var install: Path

    @Test
    fun `finds the plugin jar next to the lib folder`() {
        val cliJar = installFile("lib/cli.jar")
        val pluginJar = installFile("plugin/cdb-gradle-plugin.jar")

        assertEquals(pluginJar, locateBundledPlugin(cliJar))
    }

    @Test
    fun `answers null when the cli jar is not in an install lib folder`() {
        val cliJar = installFile("build/cli.jar")
        installFile("plugin/cdb-gradle-plugin.jar")

        assertNull(locateBundledPlugin(cliJar))
    }

    @Test
    fun `answers null when the install has no plugin folder`() {
        val cliJar = installFile("lib/cli.jar")

        assertNull(locateBundledPlugin(cliJar))
    }

    private fun installFile(relativePath: String): Path {
        val file = install.resolve(relativePath)
        Files.createDirectories(file.parent)
        return Files.createFile(file)
    }
}
