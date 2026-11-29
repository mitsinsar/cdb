package dev.cdb.cli.launch

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandFailure
import dev.cdb.cli.ExitCode
import dev.cdb.cli.client.ClientResult
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.onShutdown
import dev.cdb.cli.stop.AppStopper
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Files
import java.nio.file.Path

private const val STOP_ON_SHUTDOWN_THREAD_NAME = "cdb-launch-stop-on-shutdown"

internal data class LaunchEnvironment(
    val variables: Map<String, String>,
    val bundledAgent: Path?,
    val clock: () -> Long,
    val pause: (Long) -> Unit,
    val newLaunchId: () -> String,
    val isStderrTerminal: Boolean,
)

internal class LaunchCommand(
    private val directory: AppDirectory,
    askInfo: (PortFile, Long) -> ClientResult,
    private val environment: LaunchEnvironment,
) : AppCommand(name = "launch") {
    private val flags by LaunchFlags()
    private val command by argument(help = LaunchText.COMMAND_HELP).multiple()
    private val launcher by lazy {
        Launcher(
            LaunchTools(
                AppProcessStarter(findNohup(environment.variables, Files::isExecutable), ::warn),
                ReadinessWatch(directory, askInfo, environment.pause),
                LaunchStopper(directory, AppStopper(environment.clock, directory::removeStale), ::warn),
                environment.clock,
            ) { action -> onShutdown(STOP_ON_SHUTDOWN_THREAD_NAME, action) },
            ::reportStage,
        )
    }

    override fun help(context: Context): String = LaunchText.HELP

    override fun helpEpilog(context: Context): String = LaunchText.EXAMPLE

    override fun run() {
        if (flags.isAttached && options.json) throw usageError(LaunchText.ATTACH_WITH_JSON)
        val settings = LaunchSettings(flags.until, flags.timeoutMs, flags.isAttached, flags.log, flags.isKeptOnFailure)
        when (val result = launcher.launch(specOrExit(), settings)) {
            is LaunchResult.Failed -> exitWith(result.failure)
            is LaunchResult.Ready -> reportReady(result)
        }
    }

    private fun specOrExit(): LaunchSpec {
        val context =
            LaunchContext(
                environment.variables,
                environment.bundledAgent,
                environment.newLaunchId(),
                directory.home.toAbsolutePath(),
                Path.of("").toAbsolutePath(),
            )
        return when (val choice = chooseLaunchSpec(flags, command, context)) {
            is SpecChoice.Built -> choice.spec
            is SpecChoice.Invalid -> throw usageError(choice.problem)
            is SpecChoice.Refused -> exitWith(CommandFailure(ExitCode.BAD_USAGE, choice.problem))
        }
    }

    private fun reportReady(ready: LaunchResult.Ready) {
        if (ready.others.isNotEmpty()) warn(LaunchPrinter.otherApps(ready.others))
        if (!flags.isAttached) {
            echo(render(ready.app))
            return
        }
        warn(LaunchPrinter.text(ready.app))
        exitWithAppCode(ready.running)
    }

    private fun render(app: LaunchedApp): String {
        if (options.json) return LaunchPrinter.json(app)
        return LaunchPrinter.text(app)
    }

    private fun exitWithAppCode(running: RunningLaunch) {
        val exitCode = launcher.awaitExit(running)
        if (exitCode != ExitCode.DONE.value) throw ProgramResult(exitCode)
    }

    private fun reportStage(stage: LaunchStage) {
        if (environment.isStderrTerminal) warn(LaunchOutcomeText.waitingFor(stage))
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }

    private fun usageError(problem: String): UsageError = UsageError(problem).apply { context = currentContext }
}
