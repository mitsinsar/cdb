package com.mitsinsar.cdb.cli.inspect

import java.io.IOException
import java.util.concurrent.TimeUnit

internal const val BROWSER_OPEN_WAIT_MS = 5_000L

internal sealed interface BrowserOpen {
    data object Opened : BrowserOpen

    data class Failed(
        val reason: String,
    ) : BrowserOpen
}

internal class BrowserOpener(
    private val osName: String,
) {
    fun open(url: String): BrowserOpen {
        val command = browserCommandFor(osName, url)
        val process =
            try {
                startDiscardingOutput(command)
            } catch (error: IOException) {
                return BrowserOpen.Failed(error.message ?: error.javaClass.name)
            }
        return outcomeOf(process, command.first())
    }
}

private fun startDiscardingOutput(command: List<String>): Process =
    ProcessBuilder(command)
        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
        .redirectError(ProcessBuilder.Redirect.DISCARD)
        .start()

private fun outcomeOf(
    process: Process,
    program: String,
): BrowserOpen {
    if (!process.waitFor(BROWSER_OPEN_WAIT_MS, TimeUnit.MILLISECONDS)) return BrowserOpen.Opened
    val exitValue = process.exitValue()
    if (exitValue != 0) return BrowserOpen.Failed(InspectText.browserExited(program, exitValue))
    return BrowserOpen.Opened
}
