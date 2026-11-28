package dev.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.cdbCommand
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.isProcessAlive
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.protocol.DecodeResult
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path

private const val COMPOSED_CONTENT_LINE = "\"Count: 0\""
private const val INCREMENT_BUTTON_NAME = "Increment"
private const val INCREMENT_BUTTON_TEXT = "\"$INCREMENT_BUTTON_NAME\" [tag=increment]"
private const val SAMPLE_WINDOW_HEADER = "window 0 \"cdb sample\""
private const val NO_APP_EXIT_CODE = 3

class CliDumpTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `prints the sample tree and exits zero`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                awaitComposedDump(cdbHome, listOf("dump"))
            }

        assertEquals(0, result.statusCode)
        assertTrue(result.stdout.startsWith(SAMPLE_WINDOW_HEADER), "Dump:\n${result.stdout}")
        assertTrue(result.stdout.contains(INCREMENT_BUTTON_TEXT), "Dump:\n${result.stdout}")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `prints json that parses back to the same tree`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val printed =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                awaitComposedDump(cdbHome, listOf("--json", "dump")).stdout.trim()
            }

        val decoded = assertInstanceOf(DecodeResult.Decoded::class.java, CommandResultCodec.decode(printed))
        val tree = assertInstanceOf(CommandResult.TreeResult::class.java, decoded.value)
        assertEquals(printed, CommandResultCodec.encode(tree))
        val names = tree.windows.flatMap { window -> flattenNodes(window.root) }.mapNotNull { node -> node.name }
        assertTrue(names.contains(INCREMENT_BUTTON_NAME), "Names in the dump: $names")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `exits three and lists running apps when the app is not found`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val (result, portFile) =
            SampleAppProcess.start(sample, cdbHome).use { app ->
                app.awaitReady()
                runCli(cdbHome, listOf("dump", "-a", "nope")) to app.portFile
            }

        assertEquals(NO_APP_EXIT_CODE, result.statusCode)
        assertEquals("", result.stdout)
        assertTrue(result.stderr.contains("${portFile.name} (pid ${portFile.pid})"), "Stderr: ${result.stderr}")
    }

    private fun awaitComposedDump(
        cdbHome: Path,
        arguments: List<String>,
    ): CliktCommandTestResult {
        val result =
            awaitValue(STARTUP_TIMEOUT_MS) {
                runCli(cdbHome, arguments).takeIf { run -> run.stdout.contains(COMPOSED_CONTENT_LINE) }
            }
        return checkNotNull(result) { "cdb ${arguments.joinToString(" ")} showed no $COMPOSED_CONTENT_LINE" }
    }

    private fun runCli(
        cdbHome: Path,
        arguments: List<String>,
    ): CliktCommandTestResult {
        val command = cdbCommand(AppDirectory(cdbHome, ::isProcessAlive))
        return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
    }
}
