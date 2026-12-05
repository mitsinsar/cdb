package com.mitsinsar.cdb.cli.mcp

import com.github.ajalt.clikt.core.CoreCliktCommand
import com.mitsinsar.cdb.cli.cdbCommand
import com.mitsinsar.cdb.client.allAliveAppDirectory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class AgentTipsTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `names only flags that exist`() {
        val known = flagNamesIn(cdbCommand(allAliveAppDirectory(home)))

        val unknown = flagsIn(AGENT_TIPS) - known

        assertEquals(emptySet<String>(), unknown)
    }

    @Test
    fun `stays under 25 lines`() {
        assertTrue(AGENT_TIPS.lines().size < MAX_TIPS_LINES)
    }

    private fun flagsIn(text: String): Set<String> = FLAG.findAll(text).map { match -> match.value }.toSet()

    private fun flagNamesIn(command: CoreCliktCommand): Set<String> =
        command.registeredOptions().flatMap { option -> option.names }.toSet() +
            command.registeredSubcommands().flatMap { subcommand -> flagNamesIn(subcommand) }

    private companion object {
        val FLAG = Regex("--[a-z][a-z-]*")
        const val MAX_TIPS_LINES = 25
    }
}
