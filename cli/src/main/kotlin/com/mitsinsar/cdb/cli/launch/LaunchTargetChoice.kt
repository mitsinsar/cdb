package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.environment.CLI_ENVIRONMENT_NAMES
import com.mitsinsar.cdb.cli.environment.EnvironmentNames
import com.mitsinsar.cdb.cli.environment.JVM_ARG_FLAG
import com.mitsinsar.cdb.cli.launch.bundle.AppBundle
import com.mitsinsar.cdb.cli.launch.bundle.BundleLookup
import com.mitsinsar.cdb.cli.launch.bundle.JavaSetting
import com.mitsinsar.cdb.cli.launch.bundle.OWN_RUNTIME_FLAG
import com.mitsinsar.cdb.cli.launch.gradle.GradleTask
import com.mitsinsar.cdb.cli.launch.gradle.GradleTaskParse
import com.mitsinsar.cdb.cli.launch.gradle.parseGradleTask
import java.nio.file.Path

internal data class TargetFlags(
    val jar: Path?,
    val classpath: String?,
    val main: String?,
    val args: List<String>,
    val java: String?,
    val command: List<String>,
    val isGradle: Boolean,
    val task: String?,
    val gradleArgs: List<String>,
)

internal data class LaunchTargetNames(
    val jar: String,
    val classpath: String,
    val main: String,
    val command: String,
    val bundle: String?,
    val args: String,
    val java: String?,
    val env: String,
    val gradle: String,
    val task: String,
    val gradleArgs: String,
    val ownRuntime: String,
    val copy: String,
    val jvmArg: String,
    val dataDir: String,
    val inject: String?,
    val environment: EnvironmentNames,
)

internal const val JAVA_FLAG = "--java"
internal const val DEFAULT_GRADLE_TASK = "run"

internal val LAUNCH_FLAGS =
    LaunchTargetNames(
        jar = "--jar",
        classpath = "--classpath",
        main = "--main",
        command = "a command after --",
        bundle = null,
        args = "--arg",
        java = JAVA_FLAG,
        env = "--env",
        gradle = "--gradle",
        task = "--task",
        gradleArgs = "--gradle-arg",
        ownRuntime = OWN_RUNTIME_FLAG,
        copy = COPY_FLAG,
        jvmArg = JVM_ARG_FLAG,
        dataDir = DATA_DIR_FLAG,
        inject = INJECT_FLAG,
        environment = CLI_ENVIRONMENT_NAMES,
    )

internal sealed interface TargetChoice {
    data class Chosen(
        val target: LaunchTarget,
    ) : TargetChoice

    data class GradleChosen(
        val task: GradleTask,
        val gradleArgs: List<String>,
        val appArgs: List<String>,
    ) : TargetChoice

    data class BundleChosen(
        val bundle: AppBundle,
        val appArgs: List<String>,
        val javaSetting: JavaSetting,
        val ownRuntimeName: String,
    ) : TargetChoice

    data class Invalid(
        val problem: String,
    ) : TargetChoice

    data class Refused(
        val problem: String,
    ) : TargetChoice
}

internal fun chooseTarget(
    flags: TargetFlags,
    names: LaunchTargetNames,
    workingDirectory: Path,
): TargetChoice =
    when (val lookup = bundleLookupOf(flags.command, workingDirectory)) {
        is BundleLookup.Found -> bundleChoice(lookup.bundle, flags, names)
        is BundleLookup.Broken -> TargetChoice.Refused(lookup.problem)
        BundleLookup.NotABundle -> missingBundleChoice(flags.command, workingDirectory) ?: notBundleChoice(flags, names)
    }

private fun notBundleChoice(
    flags: TargetFlags,
    names: LaunchTargetNames,
): TargetChoice {
    if (flags.isGradle) return gradleChoice(flags, names)
    val gradleOnlyFlag = givenGradleOnlyFlag(flags, names)
    if (gradleOnlyFlag != null) return TargetChoice.Invalid(LaunchTargetText.needsGradle(gradleOnlyFlag, names))
    return javaTargetChoice(flags, names)
}

private fun javaTargetChoice(
    flags: TargetFlags,
    names: LaunchTargetNames,
): TargetChoice {
    val isMainClassGiven = flags.classpath != null || flags.main != null
    val givenFormCount =
        listOf(flags.jar != null, isMainClassGiven, flags.command.isNotEmpty()).count { isGiven ->
            isGiven
        }
    if (givenFormCount != 1) return TargetChoice.Invalid(LaunchTargetText.oneTarget(names))
    if (flags.command.isNotEmpty()) return commandChoice(flags, names)
    if (flags.jar != null) return TargetChoice.Chosen(LaunchTarget.Jar(flags.jar, flags.args))
    return mainClassChoice(flags, names)
}

private fun givenGradleOnlyFlag(
    flags: TargetFlags,
    names: LaunchTargetNames,
): String? {
    if (flags.task != null) return names.task
    if (flags.gradleArgs.isNotEmpty()) return names.gradleArgs
    return null
}

private fun gradleChoice(
    flags: TargetFlags,
    names: LaunchTargetNames,
): TargetChoice {
    val conflictingFlag = givenNonGradleFlag(flags, names)
    if (conflictingFlag != null) return TargetChoice.Invalid(LaunchTargetText.notWithGradle(conflictingFlag, names))
    return when (val parsed = parseGradleTask(flags.task ?: DEFAULT_GRADLE_TASK)) {
        is GradleTaskParse.Parsed -> TargetChoice.GradleChosen(parsed.task, flags.gradleArgs, flags.args)
        is GradleTaskParse.Invalid -> TargetChoice.Invalid(LaunchTargetText.invalidTask(parsed.problem, names))
    }
}

private fun givenNonGradleFlag(
    flags: TargetFlags,
    names: LaunchTargetNames,
): String? =
    listOfNotNull(
        names.jar.takeIf { flags.jar != null },
        names.classpath.takeIf { flags.classpath != null },
        names.main.takeIf { flags.main != null },
        names.command.takeIf { flags.command.isNotEmpty() },
        names.java.takeIf { flags.java != null },
    ).firstOrNull()

private fun commandChoice(
    flags: TargetFlags,
    names: LaunchTargetNames,
): TargetChoice {
    if (flags.args.isNotEmpty() || flags.java != null) {
        return TargetChoice.Invalid(LaunchTargetText.argAndJavaNeedJar(names))
    }
    return TargetChoice.Chosen(LaunchTarget.Command(flags.command))
}

private fun mainClassChoice(
    flags: TargetFlags,
    names: LaunchTargetNames,
): TargetChoice {
    val classpath = flags.classpath ?: return TargetChoice.Invalid(LaunchTargetText.classpathWithMain(names))
    val main = flags.main ?: return TargetChoice.Invalid(LaunchTargetText.classpathWithMain(names))
    return TargetChoice.Chosen(LaunchTarget.MainClass(classpath, main, flags.args))
}
