package com.mitsinsar.cdb.cli.launch

import java.io.IOException
import java.lang.ProcessBuilder.Redirect
import java.nio.file.Path

internal data class ProcessStart(
    val built: BuiltProcess,
    val cwd: Path?,
)

internal sealed interface AppOutput {
    data class Detached(
        val logFile: Path,
    ) : AppOutput

    data object Attached : AppOutput

    data class AttachedWithLog(
        val logFile: Path,
    ) : AppOutput
}

internal data class StartedProcess(
    val process: Process,
    val tee: OutputTee?,
)

internal class AppProcessStarter(
    private val hangupGuard: HangupGuard,
    private val warn: (String) -> Unit,
) {
    fun start(
        start: ProcessStart,
        output: AppOutput,
    ): StartedProcess =
        when (output) {
            is AppOutput.Detached -> StartedProcess(startDetached(start, output.logFile), tee = null)
            AppOutput.Attached -> StartedProcess(processBuilder(start, start.built.command).inheritIO().start(), null)
            is AppOutput.AttachedWithLog -> startAttachedWithLog(start, output.logFile)
        }

    private fun startDetached(
        start: ProcessStart,
        logFile: Path,
    ): Process {
        if (hangupGuard == HangupGuard.Missing) warn(LaunchText.NO_NOHUP)
        val builder = processBuilder(start, detachedCommand(start.built.command, hangupGuard))
        builder.redirectErrorStream(true).redirectOutput(Redirect.appendTo(logFile.toFile()))
        val process = builder.start()
        closeInputOrStop(process)
        return process
    }

    private fun startAttachedWithLog(
        start: ProcessStart,
        logFile: Path,
    ): StartedProcess {
        val process = processBuilder(start, start.built.command).redirectInput(Redirect.INHERIT).start()
        try {
            return StartedProcess(process, OutputTee.start(process, logFile))
        } catch (error: IOException) {
            process.destroyForcibly()
            throw error
        }
    }
}

internal fun outputOf(
    settings: LaunchSettings,
    options: LaunchOptions,
): AppOutput {
    val log = settings.log
    if (!settings.isAttached) return AppOutput.Detached(log ?: defaultLogFile(options.cdbHome, options.launchId))
    if (log == null) return AppOutput.Attached
    return AppOutput.AttachedWithLog(log)
}

internal val AppOutput.logFile: Path?
    get() =
        when (this) {
            is AppOutput.Detached -> logFile
            AppOutput.Attached -> null
            is AppOutput.AttachedWithLog -> logFile
        }

internal fun closeInputOrStop(process: Process) {
    try {
        process.outputStream.close()
    } catch (error: IOException) {
        process.destroyForcibly()
        throw error
    }
}

private fun processBuilder(
    start: ProcessStart,
    command: List<String>,
): ProcessBuilder {
    val builder = ProcessBuilder(command)
    applyEnvironment(builder.environment(), start.built.environment)
    start.cwd?.let { cwd -> builder.directory(cwd.toFile()) }
    return builder
}

private fun applyEnvironment(
    environment: MutableMap<String, String>,
    changes: Map<String, String?>,
) {
    changes.forEach { (key, value) ->
        if (value == null) environment.remove(key) else environment[key] = value
    }
}
