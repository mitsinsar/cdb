package com.mitsinsar.cdb.agent.process

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.URLClassLoader

class ClassLoadersTest {
    @Test
    fun `puts the system loader first and adds each thread's context loader once`() {
        val contextLoader = URLClassLoader(emptyArray(), null)
        val threads = List(2) { Thread {}.apply { contextClassLoader = contextLoader } }

        val loaders = classLoadersOf(threads)

        assertEquals(listOf(ClassLoader.getSystemClassLoader(), contextLoader), loaders)
    }
}
