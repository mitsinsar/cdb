@file:OptIn(InternalCdbApi::class)

package dev.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import dev.cdb.cli.cdbCommand
import dev.cdb.cli.parseWithExitCodes
import dev.cdb.client.InternalCdbApi
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.isProcessAlive
import java.nio.file.Path

fun runCli(
    cdbHome: Path,
    arguments: List<String>,
): CliktCommandTestResult {
    val command = cdbCommand(AppDirectory(cdbHome, ::isProcessAlive, System.err::println))
    return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
}
