package dev.cdb.cli.mcp

import dev.cdb.cli.environment.EnvironmentChoice
import dev.cdb.cli.environment.EnvironmentSettings
import dev.cdb.cli.environment.chooseEnvironment
import dev.cdb.cli.launch.DEFAULT_LAUNCH_TIMEOUT_MS
import dev.cdb.cli.launch.LaunchContext
import dev.cdb.cli.launch.LaunchEnvironment
import dev.cdb.cli.launch.LaunchInputs
import dev.cdb.cli.launch.LaunchPrinter
import dev.cdb.cli.launch.LaunchResult
import dev.cdb.cli.launch.LaunchSettings
import dev.cdb.cli.launch.LaunchSpec
import dev.cdb.cli.launch.LaunchStorage
import dev.cdb.cli.launch.Launcher
import dev.cdb.cli.launch.RequestedLaunch
import dev.cdb.cli.launch.SpecChoice
import dev.cdb.cli.launch.TargetFlags
import dev.cdb.cli.launch.Until
import dev.cdb.cli.launch.chooseLaunchSpec
import dev.cdb.cli.launch.launchContextOf
import dev.cdb.cli.launch.recordLaunch
import dev.cdb.cli.text.quoted
import dev.cdb.mcp.tools.cdb.LaunchRequest
import dev.cdb.mcp.tools.cdb.LaunchUntil
import dev.cdb.mcp.tools.cdb.ParameterName
import dev.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Files
import java.nio.file.Path

internal class LaunchCall(
    private val launcher: Launcher,
    private val environment: LaunchEnvironment,
    private val storage: LaunchStorage,
) {
    fun launch(request: LaunchRequest): ToolAnswer {
        val cwd = request.cwd?.let(Path::of)
        if (cwd != null && !Files.isDirectory(cwd)) {
            return ToolAnswer.InvalidArguments(McpToolText.noSuchFolder(quoted(ParameterName.CWD), cwd))
        }
        val given = givenEnvironmentOf(request.locale, request.timeZone, request.scale)
        val settings =
            when (val choice = chooseEnvironment(given, request.jvmArgs, environment.osName)) {
                is EnvironmentChoice.Chosen -> choice.settings
                is EnvironmentChoice.Refused -> return ToolAnswer.InvalidArguments(choice.message)
            }
        return launchWith(request, CheckedArguments(cwd, settings))
    }

    private fun launchWith(
        request: LaunchRequest,
        checked: CheckedArguments,
    ): ToolAnswer {
        val context = launchContextOf(environment, storage.cdbHome)
        val requested = requestedLaunchOf(request, checked)
        return when (val choice = chooseLaunchSpec(requested, context, LAUNCH_PARAMETERS)) {
            is SpecChoice.Built -> launchSpec(choice.spec, request, inputsOf(requested, context, request))
            is SpecChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
            is SpecChoice.Refused -> ToolAnswer.Failed(choice.problem)
        }
    }

    private fun launchSpec(
        spec: LaunchSpec,
        request: LaunchRequest,
        inputs: LaunchInputs,
    ): ToolAnswer =
        when (val result = launcher.launch(spec, settingsOf(request))) {
            is LaunchResult.Failed -> failedWith(result.failure)
            is LaunchResult.Ready -> readyAnswer(result).also { recordLaunch(storage.records, inputs, result.app) }
        }
}

private fun inputsOf(
    requested: RequestedLaunch,
    context: LaunchContext,
    request: LaunchRequest,
): LaunchInputs = LaunchInputs(requested, context.workingDirectory, untilOf(request.until), null)

private data class CheckedArguments(
    val cwd: Path?,
    val environment: EnvironmentSettings,
)

private fun requestedLaunchOf(
    request: LaunchRequest,
    checked: CheckedArguments,
): RequestedLaunch =
    RequestedLaunch(
        target = targetFlagsOf(request),
        jvmArgs = request.jvmArgs,
        env = request.env,
        unsetEnv = emptyList(),
        cwd = checked.cwd,
        name = request.name,
        dataDir = request.dataDir?.let(Path::of),
        agent = null,
        inject = null,
        environment = checked.environment,
    )

private fun targetFlagsOf(request: LaunchRequest): TargetFlags =
    TargetFlags(
        jar = request.jar?.let(Path::of),
        classpath = request.classpath,
        main = request.main,
        args = request.args,
        java = null,
        command = request.command,
    )

private fun settingsOf(request: LaunchRequest): LaunchSettings =
    LaunchSettings(
        until = untilOf(request.until),
        timeoutMs = request.timeoutMs ?: DEFAULT_LAUNCH_TIMEOUT_MS,
        isAttached = false,
        log = null,
        isKeptOnFailure = request.keepOnFailure,
    )

private fun untilOf(until: LaunchUntil?): Until =
    when (until) {
        LaunchUntil.AGENT -> Until.AGENT
        LaunchUntil.WINDOW, null -> Until.WINDOW
    }

private fun readyAnswer(ready: LaunchResult.Ready): ToolAnswer {
    val warnings = listOfNotNull(ready.others.takeIf { others -> others.isNotEmpty() }?.let(LaunchPrinter::otherApps))
    return succeeded(LaunchPrinter.text(ready.app), LaunchPrinter.json(ready.app), warnings)
}
