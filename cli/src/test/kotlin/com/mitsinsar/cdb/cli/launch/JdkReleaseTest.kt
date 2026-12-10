package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class JdkReleaseTest {
    @TempDir
    lateinit var temp: Path

    @Test
    fun `reads the java version from the release file of the given java`() {
        val java = writeSampleJdk(temp, javaVersion = "17.0.9")

        assertEquals(17, readJdkJavaMajor(java.toString(), emptyMap()))
    }

    @Test
    fun `reads the java version of java found on the path`() {
        val java = writeSampleJdk(temp, javaVersion = "21")

        assertEquals(21, readJdkJavaMajor("java", mapOf("PATH" to java.parent.toString())))
    }

    @Test
    fun `reads the java version of a given java whose file ends in exe`() {
        val java = writeSampleJdk(temp, javaVersion = "21")
        Files.move(java, java.resolveSibling("java.exe"))

        assertEquals(21, readJdkJavaMajor(java.toString(), emptyMap()))
    }

    @Test
    fun `reads no version when java has no release file`() {
        assertNull(readJdkJavaMajor(temp.resolve("bin/java").toString(), emptyMap()))
    }
}
