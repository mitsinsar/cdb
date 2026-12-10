package com.mitsinsar.cdb.integration

import java.util.Base64
import java.util.concurrent.TimeUnit

private const val WMI_TIMEOUT_SECONDS = 60L
private const val PID_SEPARATOR = '\t'
private const val WMI_COMMAND_LINES_SCRIPT =
    "Get-CimInstance Win32_Process | ForEach-Object { \"$(\$_.ProcessId)`t$(\$_.CommandLine)\" }"

// Windows does not give Java the arguments of other processes, so there the command lines come from WMI. The script
// goes encoded, since Java passes the quotes inside an argument to a Windows program unescaped.
fun commandLinesByPid(): Map<Long, String> = if (isWindowsHost) wmiCommandLines() else processHandleCommandLines()

fun commandLineOf(process: ProcessHandle): String = commandLinesByPid()[process.pid()].orEmpty()

private fun processHandleCommandLines(): Map<Long, String> =
    ProcessHandle
        .allProcesses()
        .toList()
        .associate { process -> process.pid() to process.info().commandLine().orElse("") }

private fun wmiCommandLines(): Map<Long, String> {
    val process =
        ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-EncodedCommand", encodedScript())
            .redirectErrorStream(true)
            .start()
    val output = process.inputStream.bufferedReader().readText()
    check(process.waitFor(WMI_TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "WMI did not list the processes in time" }
    check(process.exitValue() == 0) { "WMI could not list the processes: $output" }
    return output.lines().mapNotNull(::pidAndCommandLineOf).toMap()
}

private fun encodedScript(): String =
    Base64.getEncoder().encodeToString(WMI_COMMAND_LINES_SCRIPT.toByteArray(Charsets.UTF_16LE))

private fun pidAndCommandLineOf(line: String): Pair<Long, String>? =
    line
        .substringBefore(PID_SEPARATOR)
        .trim()
        .toLongOrNull()
        ?.let { pid -> pid to line.substringAfter(PID_SEPARATOR, "") }
