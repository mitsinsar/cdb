package com.mitsinsar.cdb.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.util.zip.ZipFile

class AgentJarContentsTest {
    @Test
    fun `ships no class outside dev cdb`() {
        val classesOutsideCdb =
            ZipFile(System.getProperty("cdb.agentJar")).use { jar ->
                jar
                    .entries()
                    .asSequence()
                    .map { entry -> entry.name }
                    .filter { name -> name.endsWith(".class") && !name.startsWith("com/mitsinsar/cdb/") }
                    .toList()
            }

        assertEquals(emptyList<String>(), classesOutsideCdb)
    }

    @Test
    fun `holds no cdb-hooks class`() {
        val hasHooksClass =
            ZipFile(System.getProperty("cdb.agentJar")).use { jar ->
                jar.entries().asSequence().any { entry -> entry.name.startsWith("com/mitsinsar/cdb/hooks/") }
            }

        assertFalse(hasHooksClass)
    }

    @Test
    fun `holds no unrelocated protocol class`() {
        val hasProtocolClass =
            ZipFile(System.getProperty("cdb.agentJar")).use { jar ->
                jar.entries().asSequence().any { entry -> entry.name.startsWith("com/mitsinsar/cdb/protocol/") }
            }

        assertFalse(hasProtocolClass)
    }
}
