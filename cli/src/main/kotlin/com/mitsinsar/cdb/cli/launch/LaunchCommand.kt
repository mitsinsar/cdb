package com.mitsinsar.cdb.cli.launch

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.cli.environment.EnvironmentChoice
import com.mitsinsar.cdb.cli.environment.EnvironmentFlags
import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.environment.chooseEnvironment
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.json.toJsonText

internal class LaunchCommand(
    private val directory: AppDirectory,
    private val setup: LaunchCommandSetup,
) : AppCommand(name = "launch") {
    private val environment = setup.environment
    private val flags by LaunchFlags()
    private val environmentFlags by EnvironmentFlags()
    private val command by argument(help = LaunchText.COMMAND_HELP).multiple()
    private val launcher by lazy {
        stageReportingLauncherFor(LauncherSetup(directory, setup.askInfo, environment, ::warn))
    }

    override fun help(context: Context): String = LaunchText.HELP

    override fun helpEpilog(context: Context): String = LaunchText.EXAMPLE

    override fun run() {
        if (flags.isAttached && options.json) throw usageError(LaunchText.ATTACH_WITH_JSON)
        val context = launchContextOf(environment, directory.home)
        val requested = flags.requested(command, environmentOrExit())
        val built = builtSpecOrExit(requested, context)
        built.warnings.forEach(::warn)
        val spec = built.spec
        when (val result = launcher.launch(spec, flags.settingsFor(spec.target))) {
            is LaunchResult.Failed -> {
                exitWith(result.failure)
            }

            is LaunchResult.Ready -> {
                reportReady(
                    result,
                    LaunchInputs(requested, context.workingDirectory, flags.until, flags.log).resolvedBy(spec),
                )
            }
        }
    }

    private fun environmentOrExit(): EnvironmentSettings =
        when (val choice = chooseEnvironment(environmentFlags.given(), flags.jvmArgs, environment.osName)) {
            is EnvironmentChoice.Chosen -> choice.settings
            is EnvironmentChoice.Refused -> exitWith(CommandFailure(ExitCode.BAD_USAGE, choice.message))
        }

    private fun builtSpecOrExit(
        requested: RequestedLaunch,
        context: LaunchContext,
    ): SpecChoice.Built =
        when (val choice = chooseLaunchSpec(requested, context, LAUNCH_FLAGS)) {
            is SpecChoice.Built -> choice
            is SpecChoice.Invalid -> throw usageError(choice.problem)
            is SpecChoice.Refused -> exitWith(CommandFailure(ExitCode.BAD_USAGE, choice.problem))
        }

    private fun reportReady(
        ready: LaunchResult.Ready,
        inputs: LaunchInputs,
    ) {
        recordLaunch(setup.records, inputs, ready.app)?.let(::warn)
        LaunchPrinter.otherApps(ready)?.let(::warn)
        if (!flags.isAttached) {
            echo(render(ready.app))
            return
        }
        warn(LaunchPrinter.text(ready.app))
        exitWithAppCode(ready.running)
    }

    private fun render(app: LaunchedApp): String {
        if (options.json) return LaunchPrinter.json(app).toJsonText()
        return LaunchPrinter.text(app)
    }

    private fun exitWithAppCode(running: RunningLaunch) {
        val exitCode = launcher.awaitExit(running)
        if (exitCode != ExitCode.DONE.value) throw ProgramResult(exitCode)
    }

    private fun warn(message: String) {
        echo(message, err = true)
    }

    private fun usageError(problem: String): UsageError = UsageError(problem).apply { context = currentContext }
}
