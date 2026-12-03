package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.ComposeVersions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProcessReaderTest {
    private val askedProperties = mutableListOf<String>()

    private val reader =
        testProcessReader { name ->
            askedProperties += name
            "value of $name"
        }

    @Test
    fun `reads every part without a thread dump`() {
        val report = reader.read(withThreads = false)

        assertEquals("value of java.version", report.runtime.javaVersion)
        assertEquals(FAKE_PROCESSORS, report.runtime.processors)
        assertTrue(report.memory.heap.usedBytes > 0, "Heap: ${report.memory.heap}")
        assertTrue(report.threads.live >= 1, "Threads: ${report.threads}")
        assertEquals(2L, report.cpu.totalMs)
        assertEquals(ComposeVersions(compose = null, skiko = null), report.compose)
        assertNull(report.threadDump)
    }

    @Test
    fun `adds the thread dump when asked`() {
        val report = reader.read(withThreads = true)

        val names = report.threadDump.orEmpty().map { thread -> thread.name }
        assertTrue(Thread.currentThread().name in names, "Threads: $names")
    }

    @Test
    fun `reads only the named system properties`() {
        reader.read(withThreads = false)

        val named =
            setOf(
                "java.version",
                "java.vendor",
                "java.vm.name",
                "java.vm.version",
                "java.vm.vendor",
                "os.name",
                "os.version",
                "os.arch",
            )
        assertEquals(named, askedProperties.toSet())
        assertEquals(named.size, askedProperties.size)
    }
}
