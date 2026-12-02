package dev.cdb.inspector.view

import dev.cdb.inspector.WindowListing
import dev.cdb.protocol.json.toJsonText
import dev.cdb.protocol.tree.Bounds
import dev.cdb.protocol.window.WindowInfo
import dev.cdb.protocol.window.WindowKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowListingJsonTest {
    @Test
    fun `writes a window listing`() {
        val window =
            WindowInfo(
                index = 0,
                title = "cdb sample",
                kind = WindowKind.FRAME,
                bounds = Bounds(x = 0.0, y = 0.0, width = 900.0, height = 400.0),
                scale = 2.0,
                states = emptyList(),
                ownerIndex = null,
            )

        val json = windowListingJson(WindowListing.Listed(listOf(window))).toJsonText()

        assertEquals("""{"state":"listed","windows":[{"index":0,"title":"cdb sample","kind":"frame"}]}""", json)
    }

    @Test
    fun `writes an unavailable listing`() {
        val json = windowListingJson(WindowListing.Unavailable("The agent is too old.")).toJsonText()

        assertEquals("""{"state":"unavailable","message":"The agent is too old."}""", json)
    }
}
