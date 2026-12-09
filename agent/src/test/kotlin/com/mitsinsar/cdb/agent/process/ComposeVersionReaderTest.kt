package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.ComposeVersions
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream

private const val COMPOSE_RESOURCE = "androidx/compose/ui/awt/ComposeWindow.class"
private const val SKIKO_RESOURCE = "org/jetbrains/skiko/Version.class"

class ComposeVersionReaderTest {
    @TempDir
    lateinit var folder: Path

    private val loaders = mutableListOf<URLClassLoader>()

    // An open loader keeps its jars open, and Windows cannot delete an open file from the temporary folder.
    @AfterEach
    fun closeLoaders() {
        loaders.forEach(URLClassLoader::close)
    }

    @Test
    fun `reads compose and skiko versions from the jar names`() {
        val loader =
            loaderOver(
                jarWith("ui-desktop-1.2.3.jar", COMPOSE_RESOURCE),
                jarWith("skiko-awt-0.4.5.jar", SKIKO_RESOURCE),
            )

        val versions = ComposeVersionReader { listOf(loader) }.read()

        assertEquals(ComposeVersions(compose = "1.2.3", skiko = "0.4.5"), versions)
    }

    @Test
    fun `reads nothing when neither resource is found`() {
        val loader = loaderOver(jarWith("other-1.0.jar", "dev/example/Main.class"))

        val versions = ComposeVersionReader { listOf(loader) }.read()

        assertEquals(ComposeVersions(compose = null, skiko = null), versions)
    }

    @Test
    fun `takes the first loader that has the resource`() {
        val empty = loaderOver(jarWith("other-1.0.jar", "dev/example/Main.class"))
        val first = loaderOver(jarWith("ui-desktop-1.5.12.jar", COMPOSE_RESOURCE))
        val second = loaderOver(jarWith("ui-desktop-1.12.2.jar", COMPOSE_RESOURCE))

        val versions = ComposeVersionReader { listOf(empty, first, second) }.read()

        assertEquals("1.5.12", versions.compose)
    }

    private fun jarWith(
        fileName: String,
        entry: String,
    ): Path {
        val jar = folder.resolve(fileName)
        JarOutputStream(Files.newOutputStream(jar)).use { output ->
            output.putNextEntry(JarEntry(entry))
            output.closeEntry()
        }
        return jar
    }

    private fun loaderOver(vararg jars: Path): ClassLoader =
        URLClassLoader(jars.map { jar -> jar.toUri().toURL() }.toTypedArray(), null).also(loaders::add)
}
