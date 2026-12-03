package com.mitsinsar.cdb.integration

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val CLI_PROPERTY = "cdb.cli"
private const val EXIT_TIMEOUT_MS = 120_000L
private const val STDOUT_FILE_NAME = "cdb-process.stdout"
private const val STDERR_FILE_NAME = "cdb-process.stderr"

data class CliProcessRequest(
    val cdbHome: Path,
    val arguments: List<String>,
    val environment: Map<String, String>,
    val workingDirectory: Path? = null,
)

fun runCliProcess(request: CliProcessRequest): ShellOutcome {
    val stdoutFile = request.cdbHome.resolve(STDOUT_FILE_NAME)
    val stderrFile = request.cdbHome.resolve(STDERR_FILE_NAME)
    val builder = cliProcessBuilder(request).redirectOutput(stdoutFile.toFile()).redirectError(stderrFile.toFile())
    val process = builder.start()
    val hasExited = process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    if (!hasExited) process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
    check(hasExited) { "cdb ${request.arguments.first()} did not exit. Stderr: ${Files.readString(stderrFile)}" }
    return ShellOutcome(process.exitValue(), Files.readString(stdoutFile), Files.readString(stderrFile))
}

private fun cliProcessBuilder(request: CliProcessRequest): ProcessBuilder {
    val cli = checkNotNull(System.getProperty(CLI_PROPERTY)) { "System property $CLI_PROPERTY is not set" }
    val builder = ProcessBuilder(listOf(cli) + request.arguments)
    request.workingDirectory?.let { folder -> builder.directory(folder.toFile()) }
    builder.environment()["CDB_HOME"] = request.cdbHome.toString()
    builder.environment()["JAVA_HOME"] = System.getProperty("java.home")
    builder.environment().putAll(request.environment)
    return builder
}
