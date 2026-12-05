package com.mitsinsar.cdb.cli.mcp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class AgentTipsDocTest {
    @Test
    fun `keeps the docs tips block equal to the tips sent`() {
        val page = Files.readString(Path.of(System.getProperty("cdb.repositoryRoot"), "docs", "agents.md"))

        assertEquals(AGENT_TIPS, pasteBlockIn(page))
    }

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
