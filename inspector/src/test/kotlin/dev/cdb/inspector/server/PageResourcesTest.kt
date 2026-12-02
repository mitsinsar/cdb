package dev.cdb.inspector.server

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageResourcesTest {
    @Test
    fun `loads the three page files from the class loader`() {
        val load = PageResources.load(javaClass.classLoader)

        val files = (load as PageLoad.Loaded).files
        assertTrue(files.html.startsWith("<!doctype html>"))
        assertTrue(files.stylesheet.startsWith(":root"))
        assertTrue(files.script.startsWith("(function ()"))
    }

    @Test
    fun `reports the missing file when the class loader has no page`() {
        val load = PageResources.load(object : ClassLoader(null) {})

        assertEquals(PageLoad.Missing("index.html"), load)
    }
}
