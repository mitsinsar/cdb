package com.mitsinsar.cdb.cli.mcp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class AgentTipsDocTest {
    @Test
    fun `keeps the docs tips block equal to the tips sent`() {
        val page =
            Files
                .readString(
                    Path.of(System.getProperty("cdb.repositoryRoot"), "docs", "agents.md"),
                ).lfLineEndings()

        assertEquals(AGENT_TIPS, pasteBlockIn(page))
    }

    // Git on Windows may check the page out with CRLF line endings.
    private fun String.lfLineEndings(): String = replace("\r\n", "\n")

    private fun pasteBlockIn(page: String): String {
        val afterHeading = page.substringAfter(PASTE_HEADING)
        return afterHeading.substringAfter(FENCE_OPEN).substringBefore(FENCE_CLOSE)
    }

    private companion object {
        const val PASTE_HEADING = "## Paste into your agent's instructions"
        const val FENCE_OPEN = "```text\n"
        const val FENCE_CLOSE = "\n```"
    }
}
