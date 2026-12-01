package dev.cdb.cli.gesture

import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CdbCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.allAliveAppDirectory
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.cli.parseWithExitCodes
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
        val kinds = listOf(TAP_KIND, DOUBLE_TAP_KIND, RIGHT_CLICK_KIND, HOVER_KIND)

        kinds.forEach { kind ->
            val output = helpOf(kind)

            assertTrue(output.contains("--mark"), "Help of ${kind.name}: $output")
        }
    }

    private fun helpOf(kind: PointerGestureKind): String {
        val runner =
            CommandRunner(
                RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore()),
            ) { _, _, _ -> error("No request expected") }
        val command = CdbCommand().subcommands(PointerGestureCommand(runner, kind))
        return command.test(listOf(kind.name, "--help")) { argv -> command.parseWithExitCodes(argv) }.output
    }
}
