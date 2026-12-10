package com.mitsinsar.cdb.integration

import java.util.concurrent.TimeUnit

private const val WMI_TIMEOUT_SECONDS = 60L
private const val PID_SEPARATOR = '\t'
private const val WMI_COMMAND_LINES_SCRIPT =
    "Get-CimInstance Win32_Process | ForEach-Object { \"$(\$_.ProcessId)`t$(\$_.CommandLine)\" }"

// Windows does not give Java the arguments of other processes, so there the command lines come from WMI.
fun commandLinesByPid(): Map<Long, String> = if (isWindowsHost) wmiCommandLines() else processHandleCommandLines()

fun commandLineOf(process: ProcessHandle): String = commandLinesByPid()[process.pid()].orEmpty()

private fun processHandleCommandLines(): Map<Long, String> =
    ProcessHandle
        .allProcesses()
        .toList()
        .associate { process -> process.pid() to process.info().commandLine().orElse("") }

private fun wmiCommandLines(): Map<Long, String> {
    val process =
        ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", WMI_COMMAND_LINES_SCRIPT)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
    val output = process.inputStream.bufferedReader().readText()
    check(process.waitFor(WMI_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "WMI did not list the processes in time" }
    return output.lines().mapNotNull(::pidAndCommandLineOf).toMap()
}

private fun pidAndCommandLineOf(line: String): Pair<Long, String>? {
    val pid = line.substringBefore(PID_SEPARATOR).trim().toLongOrNull() ?: return null
    return pid to line.substringAfter(PID_SEPARATOR, "")
}
