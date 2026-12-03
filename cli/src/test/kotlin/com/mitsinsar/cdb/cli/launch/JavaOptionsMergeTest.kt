package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

class JavaOptionsMergeTest {
    @Test
    fun `uses only the added options when nothing exists`() {
        assertEquals("-Da=1 -Db=2", mergeJavaOptions(existing = null, added = listOf("-Da=1", "-Db=2")))
    }

    @Test
    fun `appends the added options after the existing ones`() {
        assertEquals("-Xmx2g -Da=1", mergeJavaOptions(existing = "-Xmx2g", added = listOf("-Da=1")))
    }

    @Test
    fun `ignores an existing value that is blank`() {
        assertEquals("-Da=1", mergeJavaOptions(existing = "  ", added = listOf("-Da=1")))
    }

    @Test
    fun `quotes an added option that contains whitespace`() {
        val merged = mergeJavaOptions(existing = null, added = listOf("-javaagent:/opt/my agent/a.jar"))

        assertEquals("\"-javaagent:/opt/my agent/a.jar\"", merged)
    }

    @Test
    fun `keeps backslashes of a quoted windows path as they are`() {
        val merged = mergeJavaOptions(null, listOf("-javaagent:C:\\Program Files\\cdb\\cdb-agent.jar"))

        assertEquals("\"-javaagent:C:\\Program Files\\cdb\\cdb-agent.jar\"", merged)
    }

    @Test
    fun `lets a real jvm read back a value with spaces and backslashes`() {
        val value = "C:\\Program Files\\my app\\agent.jar"
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val builder = ProcessBuilder(java, "-XshowSettings:properties", "-version").redirectErrorStream(true)
        builder.environment()["JDK_JAVA_OPTIONS"] = mergeJavaOptions(null, listOf("-Dcdb.probe=$value"))

        val output =
            builder
                .start()
                .inputStream
                .bufferedReader()
                .readText()

        assertTrue(output.lines().any { line -> line.trim() == "cdb.probe = $value" }, output)
    }
}
