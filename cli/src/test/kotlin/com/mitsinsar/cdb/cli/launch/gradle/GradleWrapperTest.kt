package com.mitsinsar.cdb.cli.launch.gradle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val WRAPPER_NAME = "gradlew-for-test"

class GradleWrapperTest {
    @TempDir
    lateinit var root: Path

    @Test
    fun `finds gradlew in the project folder`() {
        val wrapper = Files.createFile(root.resolve(WRAPPER_NAME))

        assertEquals(wrapper, findGradleWrapper(root, WRAPPER_NAME))
    }

    @Test
    fun `finds gradlew in a parent folder`() {
        val wrapper = Files.createFile(root.resolve(WRAPPER_NAME))
        val project = Files.createDirectories(root.resolve("apps/desktop"))

        assertEquals(wrapper, findGradleWrapper(project, WRAPPER_NAME))
    }

    @Test
    fun `prefers the nearest gradlew`() {
        Files.createFile(root.resolve(WRAPPER_NAME))
        val project = Files.createDirectories(root.resolve("desktop"))
        val nearest = Files.createFile(project.resolve(WRAPPER_NAME))

        assertEquals(nearest, findGradleWrapper(project, WRAPPER_NAME))
    }

    @Test
    fun `answers null when no folder up to the root holds gradlew`() {
        val project = Files.createDirectories(root.resolve("desktop"))

        assertNull(findGradleWrapper(project, WRAPPER_NAME))
    }

    @Test
    fun `ignores a folder named like gradlew`() {
        val project = Files.createDirectories(root.resolve("desktop"))
        Files.createDirectories(project.resolve(WRAPPER_NAME))

        assertNull(findGradleWrapper(project, WRAPPER_NAME))
    }

    @Test
    fun `names the batch wrapper on windows`() {
        assertEquals("gradlew.bat", gradleWrapperName("Windows 11"))
    }

    @Test
    fun `names the shell wrapper elsewhere`() {
        assertEquals("gradlew", gradleWrapperName("Mac OS X"))
    }
}
