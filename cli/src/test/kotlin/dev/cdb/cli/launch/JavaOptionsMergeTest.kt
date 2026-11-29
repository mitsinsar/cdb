package dev.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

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
}
