@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.github.ajalt.clikt.testing.CliktCommandTestResult
import com.github.ajalt.clikt.testing.test
import com.mitsinsar.cdb.cli.cdbCommand
import com.mitsinsar.cdb.cli.parseWithExitCodes
import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.isProcessAlive
import java.nio.file.Path

fun runCli(
    cdbHome: Path,
    arguments: List<String>,
): CliktCommandTestResult {
    val command = cdbCommand(AppDirectory(cdbHome, ::isProcessAlive, System.err::println))
    return command.test(arguments) { argv -> command.parseWithExitCodes(argv) }
}
