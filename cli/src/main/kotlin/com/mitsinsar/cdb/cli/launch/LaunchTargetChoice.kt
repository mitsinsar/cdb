package com.mitsinsar.cdb.cli.launch

import java.nio.file.Path

internal data class TargetFlags(
    val jar: Path?,
    val classpath: String?,
    val main: String?,
    val args: List<String>,
    val java: String?,
    val command: List<String>,
)

internal data class LaunchTargetNames(
    val jar: String,
    val classpath: String,
    val main: String,
    val command: String,
    val args: String,
    val java: String?,
)

internal const val JAVA_FLAG = "--java"

internal val LAUNCH_FLAGS =
    LaunchTargetNames("--jar", "--classpath", "--main", "a command after --", "--arg", JAVA_FLAG)

internal sealed interface TargetChoice {
    data class Chosen(
        val target: LaunchTarget,
    ) : TargetChoice

    data class Invalid(
        val problem: String,
    ) : TargetChoice
}

internal fun chooseTarget(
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
