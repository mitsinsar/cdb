package dev.cdb.inspector.page

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val PAGE_FOLDER = "dev/cdb/inspector/page/"

private val PAGE_STATE_TEMPLATES =
    listOf(
        "state-loading",
        "state-no-window",
        "state-failed",
        "state-stopped",
        "state-no-token",
        "tree-empty",
        "status-captured",
        "status-selected",
        "status-no-element",
        "status-gone",
    )

private val FORBIDDEN_CALLS =
    listOf("innerHTML", "outerHTML", "insertAdjacentHTML", "document.write", "eval(", "new Function")

private val ID_LOOKUP = Regex("""\b(?:byId|showState|say|fillText|cloneTemplate|failureOf)\("([a-z][a-z0-9-]*)"""")
private val HTML_ID = Regex("""\bid="([^"]+)"""")
private val TOKEN_BLOCK = Regex(""":root\s*\{[^}]*}""")
private val COLOUR_LITERAL = Regex("""#[0-9a-fA-F]{3,8}\b|\brgba?\(|\bhsla?\(""")

class PageFilesTest {
    private val html = pageFile("index.html")
    private val stylesheet = pageFile("inspector.css")
    private val script = pageFile("inspector.js")

    @Test
    fun `finds every id the script looks up in the page`() {
        val lookedUp = ID_LOOKUP.findAll(script).map { match -> match.groupValues[1] }.toSet()
        val declared = HTML_ID.findAll(html).map { match -> match.groupValues[1] }.toSet()

        assertTrue(lookedUp.isNotEmpty())
        assertEquals(emptySet<String>(), lookedUp - declared)
    }

    @Test
    fun `has a template for every page state`() {
        val missing = PAGE_STATE_TEMPLATES.filterNot { id -> """<template id="$id"""" in html }

        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun `never writes markup from the script`() {
        val found = FORBIDDEN_CALLS.filter { call -> call in script }

        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun `loads nothing from another host`() {
        val external =
            listOf(html, stylesheet, script).filter { text ->
                "http:" in text || "https:" in text ||
                    "=\"//" in text
            }

        assertEquals(emptyList<String>(), external)
    }

    @Test
    fun `has no inline script or style`() {
        val scriptTags = Regex("""<script\b[^>]*>""").findAll(html).map { match -> match.value }.toList()

        assertTrue(scriptTags.isNotEmpty())
        assertTrue(scriptTags.all { tag -> " src=" in tag }, scriptTags.toString())
        assertFalse("<style" in html)
        assertFalse(Regex("""\sstyle=""").containsMatchIn(html))
        assertFalse(Regex("""\son[a-z]+=""").containsMatchIn(html))
    }

    @Test
    fun `uses colours only through tokens`() {
        val outsideTokens = stylesheet.replace(TOKEN_BLOCK, "")

        assertEquals(2, TOKEN_BLOCK.findAll(stylesheet).count())
        assertTrue("prefers-color-scheme: dark" in stylesheet)
        assertEquals(
            emptyList<String>(),
            COLOUR_LITERAL
                .findAll(outsideTokens + script)
                .map { match ->
                    match.value
                }.toList(),
        )
    }

    private fun pageFile(name: String): String {
        val stream =
            checkNotNull(javaClass.classLoader.getResourceAsStream(PAGE_FOLDER + name)) { "No page file $name" }
        return stream.use { input -> input.readBytes().toString(Charsets.UTF_8) }
    }
}
