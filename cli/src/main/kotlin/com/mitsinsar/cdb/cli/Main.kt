package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.parsers.CommandLineParser
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.CdbHome
import com.mitsinsar.cdb.client.discovery.isProcessAlive

private const val HEADLESS_PROPERTY = "java.awt.headless"

fun main(arguments: Array<String>) {
    // Set before any AWT class loads: on macOS, AWT otherwise shows a Dock icon while the CLI draws.
    System.setProperty(HEADLESS_PROPERTY, true.toString())
    val command = cdbCommand(AppDirectory(CdbHome.resolve(), ::isProcessAlive, System.err::println))
    CommandLineParser.main(command) { command.parseWithExitCodes(arguments.asList()) }
}
