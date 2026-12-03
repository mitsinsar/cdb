package com.mitsinsar.cdb.inspector.server

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageResourcesTest {
    @Test
    fun `loads every page file under its route`() {
        val load = PageResources.load(javaClass.classLoader)

        val routes = (load as PageLoad.Loaded).files.byRoute.keys
        val expected = listOf("/") + (STYLESHEET_FILES + SCRIPT_FILES).map { name -> "/$name" }
        assertEquals(expected.toSet(), routes)
    }

    @Test
    fun `serves the page itself at the root`() {
        val load = PageResources.load(javaClass.classLoader)

        val page = (load as PageLoad.Loaded).files.byRoute.getValue("/")
        assertEquals(PageFile("text/html; charset=utf-8", page.text), page)
        assertTrue(page.text.startsWith("<!doctype html>"))
    }

    @Test
    fun `reports the missing file when the class loader has no page`() {
        val load = PageResources.load(object : ClassLoader(null) {})

        assertEquals(PageLoad.Missing("index.html"), load)
    }
}
