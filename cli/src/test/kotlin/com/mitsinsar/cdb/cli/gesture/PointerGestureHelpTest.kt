package com.mitsinsar.cdb.cli.gesture

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CdbCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.allAliveAppDirectory
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private val WHITESPACE = Regex("\\s+")

class PointerGestureHelpTest {
    @TempDir
    lateinit var home: Path

    @Test
    fun `shows the help line and example of the kind`() {
        val kinds = listOf(DOUBLE_TAP_KIND, RIGHT_CLICK_KIND, HOVER_KIND)

        kinds.forEach { kind ->
            val output = helpOf(kind).replace(WHITESPACE, " ")

            assertTrue(output.contains(kind.help.replace(WHITESPACE, " ")), "Help of ${kind.name}: $output")
            assertTrue(output.contains(kind.example.replace(WHITESPACE, " ")), "Help of ${kind.name}: $output")
        }
    }

    @Test
    fun `lists the mark flag`() {
        val pointerCommands =
            listOf(TAP_KIND, DOUBLE_TAP_KIND, RIGHT_CLICK_KIND, HOVER_KIND).associate { kind ->
                kind.name to { runner: CommandRunner -> PointerGestureCommand(runner, kind, NO_PROGRESS) }
            }
        val commands = pointerCommands + (LONG_PRESS_NAME to { runner -> LongPressCommand(runner, NO_PROGRESS) })

        commands.forEach { (name, newCommand) ->
            val output = helpOf(name, newCommand)

            assertTrue(output.contains("--mark"), "Help of $name: $output")
        }
    }

    private fun helpOf(kind: PointerGestureKind): String =
        helpOf(kind.name) { runner -> PointerGestureCommand(runner, kind, NO_PROGRESS) }

    private fun helpOf(
        name: String,
        newCommand: (CommandRunner) -> CliktCommand,
    ): String {
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, _, _ -> error("No request expected") }
        val command = CdbCommand().subcommands(newCommand(runner))
        return command.test(listOf(name, "--help")) { argv -> command.parseWithExitCodes(argv) }.output
    }
}
