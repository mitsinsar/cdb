package dev.cdb.inspector.page

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val LIVE_STATUS_TEMPLATE =
    """<template id="status-live">Live: a new capture every {interval}</template>"""
private const val SESSION_INTERVAL_READ = "page.liveInterval = session.liveInterval;"
private const val LIVE_STATUS_FILL = """say("status-live", { interval: page.liveInterval })"""
private const val PAGE_STATE_SCRIPT = "page-state.js"
private const val LIVE_SCRIPT = "live.js"
private val HALTING_STATES = Regex("""const HALTING_STATES = new Set\(\[([^\]]*)]\)""")
private const val LIVE_HALT_CHECK = "!page.isHalted"
private const val LIVE_OFF_SAID = """say("status-live-off", {})"""
private const val ENTRY_SCRIPT = "inspector.js"
private const val API_SCRIPT = "api.js"
private const val FINDINGS_SCRIPT = "findings.js"
private const val SUMMARY_SHOWN = """byId("findings-summary").textContent = view.summary;"""
private const val TREE_STYLESHEET = "tree.css"
private val TREE_BLOCK = Regex("""(?m)^\.tree \{[^}]*}""")
private const val ROWS_AS_WIDE_AS_THE_LONGEST = "grid-template-columns: minmax(100%, max-content);"
private const val ANNOUNCE_SCRIPT = "announce.js"
private const val CAPTURED_SAID = """say("status-captured"""
private val LIVE_SAYS_ONLY_A_CHANGE = Regex("""if \(wasShowingState\) \{\s*sayShown\(shown\);""")
private const val PICTURE_SCRIPT = "picture.js"
private val KEPT_ACROSS_CAPTURE =
    mapOf(
        "tree.js" to listOf("focusedPathIn(tree)", "refocus(tree, focusedPath);", "restoreHover(rows, hoveredPath);"),
        "findings.js" to listOf("focusedPathIn(list)", "refocus(list, focusedPath);"),
    )
private const val WINDOWS_SCRIPT = "windows.js"
private const val FOLLOW_WINDOW_SCRIPT = "follow-window.js"
private val FALLBACK_STEPS =
    listOf("""outcome.state !== "noWindow"""", "fallbackOf(await loadWindows())", "chooseWindow(fallback.index);")
private const val CAPTURE_CALL = "await capture()"
private const val WINDOWS_LISTED_ON_STATE_CHANGE = """outcome.state !== "noWindow" || page.shownState === stateBefore"""
private val FALLBACK_WHEN_UNLISTED =
    Regex("""if \(listing\.state !== "listed"\) \{\s*return choiceOtherThanCurrent\(FIRST_WINDOW_INDEX\);""")
private const val FIRST_WINDOW_INDEX_IS_ZERO = "const FIRST_WINDOW_INDEX = 0;"
private val STATE_FILLED_LATER = Regex("""setTimeout\(function \(\) \{[\s\S]*?container\.replaceChildren\(""")
private const val PICKER_FOR_NO_WINDOW = "page.shownState.id === NO_WINDOW_STATE"
private const val WINDOWS_UNAVAILABLE_SAID = """say("status-windows-unavailable"""
private val WINDOW_CHOICE_CLEARS_SELECTION =
    Regex("""function chooseWindow\(index\) \{\s*page\.windowIndex = index;\s*page\.selectedPath = null;""")
private const val WINDOW_CHOSEN = "chooseWindow(Number(event.target.value));"
private const val CAPTURE_SCRIPT = "capture.js"
private const val DROPPED_CAPTURE = "if (page.isCapturing)"
private const val QUEUED_CAPTURE = "captures.running.then("
private val POLITE_PAGE_STATE = Regex("""<section id="page-state"[^>]*\baria-live="polite"""")
private const val STATE_SHOWN = "container.hidden = false;"
private const val STATE_FILLED = "container.replaceChildren("
private const val REPEATED_STATE_CHECK = "page.shownState.key === key"
private val FAILED_ON_UNREADABLE_ANSWER =
    Regex("""try \{\s*return await response\.json\(\);\s*} catch \(\w+\) \{\s*throw failureOf\("state-failed"""")
private val RELOAD_ON_HASH_CHANGE =
    Regex("""addEventListener\("hashchange", (\w+)\)[\s\S]*function \1\(\) \{\s*location\.reload\(\);""")

class PageBehaviourTest {
    private val page = LoadedPage()

    @Test
    fun `fills the live status from the session's interval`() {
        val sessionReads = page.scripts.values.count { script -> SESSION_INTERVAL_READ in script }
        val liveStatusFills = page.scripts.values.count { script -> LIVE_STATUS_FILL in script }

        assertTrue(LIVE_STATUS_TEMPLATE in page.html, "The live status template does not take {interval}")
        assertEquals(1, sessionReads)
        assertEquals(1, liveStatusFills)
    }

    @Test
    fun `stops live while the page shows the stopped or no token state`() {
        val haltingStates = HALTING_STATES.find(page.script(PAGE_STATE_SCRIPT))?.groupValues?.get(1)

        assertEquals(setOf("state-stopped", "state-no-token"), quotedNamesIn(haltingStates.orEmpty()))
        assertTrue(LIVE_HALT_CHECK in page.script(LIVE_SCRIPT), "live.js schedules captures while halted")
    }

    @Test
    fun `reloads the page when the address's token changes`() {
        val entry = page.script(ENTRY_SCRIPT)

        assertTrue(RELOAD_ON_HASH_CHANGE.containsMatchIn(entry), "inspector.js does not reload on hashchange")
    }

    @Test
    fun `shows the failed state when an answer is not json`() {
        val api = page.script(API_SCRIPT)

        assertTrue(FAILED_ON_UNREADABLE_ANSWER.containsMatchIn(api), "api.js does not catch an unreadable answer")
    }

    @Test
    fun `announces a page state once when it changes`() {
        val pageState = page.script(PAGE_STATE_SCRIPT)

        assertTrue(POLITE_PAGE_STATE.containsMatchIn(page.html), "#page-state is not a polite live region")
        assertTrue(pageState.indexOf(STATE_SHOWN) in 0 until pageState.indexOf(STATE_FILLED), pageState)
        assertTrue(REPEATED_STATE_CHECK in pageState, "page-state.js replaces a state that did not change")
    }

    @Test
    fun `says when live is turned off`() {
        assertTrue(LIVE_OFF_SAID in page.script(LIVE_SCRIPT), "live.js says nothing when live is turned off")
    }

    @Test
    fun `runs a capture asked for while one is running once it ends`() {
        val capture = page.script(CAPTURE_SCRIPT)

        assertFalse(DROPPED_CAPTURE in capture, "capture.js drops a capture asked for while one runs")
        assertTrue(QUEUED_CAPTURE in capture, "capture.js does not queue a capture after the running one")
    }

    @Test
    fun `clears the selection when another window is chosen`() {
        val windows = page.script(WINDOWS_SCRIPT)

        assertTrue(WINDOW_CHOICE_CLEARS_SELECTION.containsMatchIn(windows), "choosing a window keeps the selection")
        assertTrue(WINDOW_CHOSEN in page.script(ENTRY_SCRIPT), "the picker does not choose through chooseWindow")
    }

    @Test
    fun `says windows cannot be listed only when the page starts`() {
        val sayers = page.scripts.filterValues { script -> WINDOWS_UNAVAILABLE_SAID in script }.keys

        assertEquals(setOf(ENTRY_SCRIPT), sayers)
    }

    @Test
    fun `falls back to the first listed window when the chosen one is gone`() {
        val followWindow = page.scripts[FOLLOW_WINDOW_SCRIPT].orEmpty()
        val capturers = page.scripts.filterValues { script -> CAPTURE_CALL in script }.keys

        assertEquals(emptyList<String>(), FALLBACK_STEPS.filterNot { step -> step in followWindow })
        assertEquals(setOf(FOLLOW_WINDOW_SCRIPT), capturers)
        assertTrue(PICKER_FOR_NO_WINDOW in page.script(WINDOWS_SCRIPT), "the picker hides when no window shows")
    }

    @Test
    fun `lists windows for the fallback only when the page state changes`() {
        val followWindow = page.script(FOLLOW_WINDOW_SCRIPT)

        assertTrue(WINDOWS_LISTED_ON_STATE_CHANGE in followWindow, "follow-window.js lists windows on every capture")
    }

    @Test
    fun `falls back to window 0 when windows cannot be listed`() {
        val followWindow = page.script(FOLLOW_WINDOW_SCRIPT)

        assertTrue(FALLBACK_WHEN_UNLISTED.containsMatchIn(followWindow), "no fallback when windows are not listed")
        assertTrue(FIRST_WINDOW_INDEX_IS_ZERO in followWindow, followWindow)
    }

    @Test
    fun `fills the page state a moment after it is shown`() {
        val pageState = page.script(PAGE_STATE_SCRIPT)

        assertTrue(STATE_FILLED_LATER.containsMatchIn(pageState), "page-state.js fills the region as it shows it")
    }

    @Test
    fun `keeps the hovered and focused rows across a capture`() {
        val missing =
            KEPT_ACROSS_CAPTURE.flatMap { (name, steps) ->
                steps.filterNot { step -> step in page.script(name) }.map { step -> "$name: $step" }
            }

        assertEquals(emptyList<String>(), missing)
        assertFalse("hideHover" in page.script(PICTURE_SCRIPT), "a new picture hides the hovered row's outline")
    }

    @Test
    fun `announces a capture only on refresh or when the page state changes`() {
        val sayers = page.scripts.filterValues { script -> CAPTURED_SAID in script }.keys

        assertEquals(setOf(ANNOUNCE_SCRIPT), sayers)
        assertTrue(LIVE_SAYS_ONLY_A_CHANGE.containsMatchIn(page.script(LIVE_SCRIPT)), "live announces every capture")
    }

    @Test
    fun `scrolls the tree sideways for a row longer than the pane`() {
        val tree = TREE_BLOCK.find(page.stylesheet(TREE_STYLESHEET))?.value.orEmpty()

        assertTrue(ROWS_AS_WIDE_AS_THE_LONGEST in tree, tree)
        assertTrue("overflow: auto;" in tree, tree)
    }

    @Test
    fun `shows the summary at the top of the accessibility panel`() {
        val panel = page.html.substringAfter("id=\"accessibility-panel\"").substringBefore("</div>")

        assertTrue(panel.indexOf("id=\"findings-summary\"") in 0 until panel.indexOf("id=\"findings\""), panel)
        assertTrue(SUMMARY_SHOWN in page.script(FINDINGS_SCRIPT), "findings.js does not show the summary")
    }

    private fun quotedNamesIn(list: String): Set<String> =
        Regex(""""([^"]+)"""").findAll(list).map { match -> match.groupValues[1] }.toSet()
}
