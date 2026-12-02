package dev.cdb.inspector.page

import dev.cdb.inspector.server.HTML_FILE
import dev.cdb.inspector.server.PageLoad
import dev.cdb.inspector.server.PageResources
import dev.cdb.inspector.server.SCRIPT_FILES
import dev.cdb.inspector.server.STYLESHEET_FILES
import dev.cdb.inspector.server.pageRouteOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val TOKENS_FILE = "tokens.css"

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
        "status-live",
        "status-live-paused",
        "status-window",
        "status-windows-unavailable",
        "window-option",
        "marker-unlabelledControl",
        "marker-unnamedElement",
    )

private val LIVE_WINDOW_AND_FINDING_IDS =
    listOf(
        "live-toggle",
        "window-picker",
        "windows-loading",
        "accessibility-tab",
        "accessibility-panel",
        "findings",
        "findings-empty",
    )

private val FORBIDDEN_CALLS =
    listOf(
        Regex("""\binnerHTML\b"""),
        Regex("""\bouterHTML\b"""),
        Regex("""\binsertAdjacentHTML\b"""),
        Regex("""\bdocument\s*\.\s*write"""),
        Regex("""\beval\s*\("""),
        Regex("""\bnew\s+Function\b"""),
        Regex("""\bDOMParser\b"""),
        Regex("""\bparseFromString\b"""),
        Regex("""\bcreateContextualFragment\b"""),
        Regex("""\bsetHTMLUnsafe\b"""),
        Regex("""\bsrcdoc\b"""),
        Regex("""\bset(?:Timeout|Interval)\s*\(\s*["'`]"""),
    )
private val ATTRIBUTE_NAME = Regex("""\bsetAttribute\s*\(\s*([^,)]*)""")
private val ALLOWED_ATTRIBUTE = Regex(""""(?:role|aria-[a-z]+)"""")
private val ADDRESS_ASSIGNMENT = Regex("""\.(?:src|href)\s*=(?!=)[^;]*""")
private const val PICTURE_ADDRESS = ".src = PICTURE_PREFIX + view.image.pngBase64"

private val ID_LOOKUP = Regex("""\b(?:byId|showState|say|fillText|cloneTemplate|failureOf)\("([a-z][a-z0-9-]*)"""")
private val HTML_ID = Regex("""\bid="([^"]+)"""")
private val LINKED_STYLESHEET = Regex("""<link rel="stylesheet" href="([^"]+)">""")
private val LINKED_SCRIPT = Regex("""<script type="module" src="([^"]+)"></script>""")
private val IMPORTED_SCRIPT = Regex("""\bfrom\s+"([^"]+)"""")
private val TOKEN_BLOCK = Regex(""":root\s*\{[^}]*}""")
private val COLOUR_LITERAL = Regex("""#[0-9a-fA-F]{3,8}\b|\brgba?\(|\bhsla?\(""")

private const val LIVE_STATUS_TEMPLATE =
    """<template id="status-live">Live: a new capture every {interval}</template>"""
private const val SESSION_INTERVAL_READ = "page.liveInterval = session.liveInterval;"
private const val LIVE_STATUS_FILL = """say("status-live", { interval: page.liveInterval })"""
private const val PAGE_STATE_SCRIPT = "page-state.js"
private const val LIVE_SCRIPT = "live.js"
private val HALTING_STATES = Regex("""const HALTING_STATES = new Set\(\[([^\]]*)]\)""")
private const val LIVE_HALT_CHECK = "!page.isHalted"

class PageFilesTest {
    private val loaded = (PageResources.load(javaClass.classLoader) as PageLoad.Loaded).files
    private val html = pageFile(HTML_FILE)
    private val stylesheets = STYLESHEET_FILES.associateWith(::pageFile)
    private val scripts = SCRIPT_FILES.associateWith(::pageFile)

    @Test
    fun `finds every id the script looks up in the page`() {
        val lookedUp = scripts.values.flatMap { script -> ID_LOOKUP.findAll(script).map { it.groupValues[1] } }.toSet()
        val declared = HTML_ID.findAll(html).map { match -> match.groupValues[1] }.toSet()

        assertEquals(emptyList<String>(), LIVE_WINDOW_AND_FINDING_IDS - lookedUp)
        assertEquals(emptySet<String>(), lookedUp - declared)
    }

    @Test
    fun `has a template for every page state`() {
        val missing = PAGE_STATE_TEMPLATES.filterNot { id -> """<template id="$id"""" in html }

        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun `links every stylesheet the server serves in order`() {
        val linked = LINKED_STYLESHEET.findAll(html).map { match -> match.groupValues[1] }.toList()

        assertEquals(STYLESHEET_FILES, linked)
    }

    @Test
    fun `reaches every script the server serves from the page`() {
        val linked = LINKED_SCRIPT.findAll(html).map { match -> match.groupValues[1] }.toList()
        val imported = scripts.values.flatMap { script -> IMPORTED_SCRIPT.findAll(script).map { it.groupValues[1] } }

        assertEquals(listOf("inspector.js"), linked)
        assertTrue(imported.all { path -> path.startsWith("./") }, imported.toString())
        assertEquals(SCRIPT_FILES.toSet(), (linked + imported.map { path -> path.removePrefix("./") }).toSet())
    }

    @Test
    fun `never writes markup from the script`() {
        val found =
            scripts.flatMap { (name, script) ->
                FORBIDDEN_CALLS.flatMap { call -> call.findAll(script).map { match -> "$name: ${match.value}" } }
            }

        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun `sets only role and aria attributes by a literal name`() {
        val names = scripts.values.flatMap { script -> ATTRIBUTE_NAME.findAll(script).map { it.groupValues[1].trim() } }

        assertTrue(names.isNotEmpty())
        assertEquals(emptyList<String>(), names.filterNot { name -> ALLOWED_ATTRIBUTE.matches(name) })
    }

    @Test
    fun `sets no address but the picture's data url`() {
        val assignments = scripts.values.flatMap { script -> ADDRESS_ASSIGNMENT.findAll(script).map { it.value } }

        assertEquals(listOf(PICTURE_ADDRESS), assignments)
    }

    @Test
    fun `loads nothing from another host`() {
        val external =
            allFiles().filter { (_, text) ->
                "http:" in text || "https:" in text ||
                    "=\"//" in text
            }

        assertEquals(emptyList<String>(), external.keys.toList())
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
    fun `keeps the colour tokens in their own stylesheet`() {
        val tokenBlocks = stylesheets.mapValues { (_, text) -> TOKEN_BLOCK.findAll(text).count() }

        assertEquals(2, tokenBlocks.getValue(TOKENS_FILE))
        assertEquals(2, tokenBlocks.values.sum())
        assertTrue("prefers-color-scheme: dark" in stylesheets.getValue(TOKENS_FILE))
    }

    @Test
    fun `uses colours only through tokens`() {
        val outsideTokens = (stylesheets + scripts).mapValues { (_, text) -> text.replace(TOKEN_BLOCK, "") }

        val literals =
            outsideTokens.flatMap { (name, text) -> COLOUR_LITERAL.findAll(text).map { "$name: ${it.value}" } }

        assertEquals(emptyList<String>(), literals)
    }

    @Test
    fun `fills the live status from the session's interval`() {
        val sessionReads = scripts.values.count { script -> SESSION_INTERVAL_READ in script }
        val liveStatusFills = scripts.values.count { script -> LIVE_STATUS_FILL in script }

        assertTrue(LIVE_STATUS_TEMPLATE in html, "The live status template does not take {interval}")
        assertEquals(1, sessionReads)
        assertEquals(1, liveStatusFills)
    }

    @Test
    fun `stops live while the page shows the stopped or no token state`() {
        val haltingStates = HALTING_STATES.find(scripts.getValue(PAGE_STATE_SCRIPT))?.groupValues?.get(1)

        assertEquals(setOf("state-stopped", "state-no-token"), quotedNamesIn(haltingStates.orEmpty()))
        assertTrue(LIVE_HALT_CHECK in scripts.getValue(LIVE_SCRIPT), "live.js schedules captures while halted")
    }

    private fun quotedNamesIn(list: String): Set<String> =
        Regex(""""([^"]+)"""").findAll(list).map { match -> match.groupValues[1] }.toSet()

    private fun allFiles(): Map<String, String> = mapOf(HTML_FILE to html) + stylesheets + scripts

    private fun pageFile(name: String): String = loaded.byRoute.getValue(pageRouteOf(name)).text
}
