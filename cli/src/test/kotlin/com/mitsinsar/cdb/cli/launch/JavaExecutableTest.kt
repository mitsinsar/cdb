package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class JavaExecutableTest {
    @Test
    fun `uses java from java home by default`() {
        val java = defaultJava(mapOf("JAVA_HOME" to "/opt/jdk"))

        assertEquals(Path.of("/opt/jdk", "bin", "java").toString(), java)
    }

    @Test
    fun `uses java on the path without java home`() {
        val java = defaultJava(emptyMap())

        assertEquals("java", java)
    }
}
