package dev.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.cdbCommand
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.isProcessAlive
import dev.cdb.cli.parseWithExitCodes
import java.nio.file.Path

fun runCli(
    cdbHome: Path,
    arguments: List<String>,
): CliktCommandTestResult {
    val command = cdbCommand(AppDirectory(cdbHome, ::isProcessAlive, System.err::println))
    return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
}
