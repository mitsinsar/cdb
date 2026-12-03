package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.environment.EnvironmentChoice
import com.mitsinsar.cdb.cli.environment.EnvironmentSettings
import com.mitsinsar.cdb.cli.environment.chooseEnvironment
import com.mitsinsar.cdb.cli.launch.LaunchContext
import com.mitsinsar.cdb.cli.launch.LaunchEnvironment
import com.mitsinsar.cdb.cli.launch.LaunchInputs
import com.mitsinsar.cdb.cli.launch.LaunchPrinter
import com.mitsinsar.cdb.cli.launch.LaunchResult
import com.mitsinsar.cdb.cli.launch.LaunchSettings
import com.mitsinsar.cdb.cli.launch.LaunchSpec
import com.mitsinsar.cdb.cli.launch.LaunchStorage
import com.mitsinsar.cdb.cli.launch.LaunchTarget
import com.mitsinsar.cdb.cli.launch.RequestedLaunch
import com.mitsinsar.cdb.cli.launch.SpecChoice
import com.mitsinsar.cdb.cli.launch.TargetFlags
import com.mitsinsar.cdb.cli.launch.Until
import com.mitsinsar.cdb.cli.launch.bundle.BundleLookup
import com.mitsinsar.cdb.cli.launch.bundleLookupOf
import com.mitsinsar.cdb.cli.launch.chooseLaunchSpec
import com.mitsinsar.cdb.cli.launch.defaultLaunchTimeoutMs
import com.mitsinsar.cdb.cli.launch.launchContextOf
import com.mitsinsar.cdb.cli.launch.recordLaunch
import com.mitsinsar.cdb.cli.launch.resolvedBy
import com.mitsinsar.cdb.cli.text.quoted
import com.mitsinsar.cdb.mcp.tools.cdb.LaunchRequest
import com.mitsinsar.cdb.mcp.tools.cdb.LaunchUntil
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Files
import java.nio.file.Path

internal class LaunchCall(
    private val launch: (LaunchSpec, LaunchSettings) -> LaunchResult,
    private val environment: LaunchEnvironment,
    private val storage: LaunchStorage,
) {
    fun launch(request: LaunchRequest): ToolAnswer {
        if (request.bundle != null && request.command.isNotEmpty()) {
            return ToolAnswer.InvalidArguments(McpToolText.BUNDLE_OR_COMMAND)
        }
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
        bundleRefusal(request, context)?.let { refusal -> return refusal }
        val requested = requestedLaunchOf(request, checked)
        return when (val choice = chooseLaunchSpec(requested, context, LAUNCH_PARAMETERS)) {
            is SpecChoice.Built -> {
                launchSpec(
                    choice,
                    request,
                    inputsOf(requested, context, request).resolvedBy(choice.spec),
                )
            }

            is SpecChoice.Invalid -> {
                ToolAnswer.InvalidArguments(choice.problem)
            }

            is SpecChoice.Refused -> {
                ToolAnswer.Failed(choice.problem)
            }
        }
    }

    private fun launchSpec(
        built: SpecChoice.Built,
        request: LaunchRequest,
        inputs: LaunchInputs,
    ): ToolAnswer =
        when (val result = launch(built.spec, settingsOf(request, built.spec.target))) {
            is LaunchResult.Failed -> {
                failedWith(result.failure)
            }

            is LaunchResult.Ready -> {
                readyAnswer(result, built.warnings).also { recordLaunch(storage.records, inputs, result.app) }
            }
        }
}

private fun bundleRefusal(
    request: LaunchRequest,
    context: LaunchContext,
): ToolAnswer? {
    val bundle = request.bundle ?: return null
    if (bundleLookupOf(listOf(bundle), context.workingDirectory) !is BundleLookup.NotABundle) return null
    return ToolAnswer.InvalidArguments(McpToolText.notAPackagedApp(bundle))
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
        isCopied = request.copy,
        isOwnRuntime = request.ownRuntime,
    )

private fun targetFlagsOf(request: LaunchRequest): TargetFlags =
    TargetFlags(
        jar = request.jar?.let(Path::of),
        classpath = request.classpath,
        main = request.main,
        args = request.args,
        java = null,
        command = request.bundle?.let(::listOf) ?: request.command,
        isGradle = request.gradle,
        task = request.task,
        gradleArgs = request.gradleArgs,
    )

private fun settingsOf(
    request: LaunchRequest,
    target: LaunchTarget,
): LaunchSettings =
    LaunchSettings(
        until = untilOf(request.until),
        timeoutMs = request.timeoutMs ?: defaultLaunchTimeoutMs(target),
        isAttached = false,
        log = null,
        isKeptOnFailure = request.keepOnFailure,
    )

private fun untilOf(until: LaunchUntil?): Until =
    when (until) {
        LaunchUntil.AGENT -> Until.AGENT
        LaunchUntil.WINDOW, null -> Until.WINDOW
    }

private fun readyAnswer(
    ready: LaunchResult.Ready,
    specWarnings: List<String>,
): ToolAnswer {
    val warnings = specWarnings + listOfNotNull(LaunchPrinter.otherApps(ready))
    return succeeded(LaunchPrinter.text(ready.app), LaunchPrinter.json(ready.app), warnings)
}
