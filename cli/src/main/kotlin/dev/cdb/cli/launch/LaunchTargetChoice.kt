package dev.cdb.cli.launch

import java.nio.file.Path

internal data class TargetFlags(
    val jar: Path?,
    val classpath: String?,
    val main: String?,
    val args: List<String>,
    val java: String?,
    val command: List<String>,
)

internal sealed interface TargetChoice {
    data class Chosen(
        val target: LaunchTarget,
    ) : TargetChoice

    data class Invalid(
        val problem: String,
    ) : TargetChoice
}

internal fun chooseTarget(flags: TargetFlags): TargetChoice {
    val isMainClassGiven = flags.classpath != null || flags.main != null
    val givenFormCount =
        listOf(flags.jar != null, isMainClassGiven, flags.command.isNotEmpty()).count { isGiven ->
            isGiven
        }
    if (givenFormCount != 1) return TargetChoice.Invalid(LaunchText.ONE_TARGET)
    if (flags.command.isNotEmpty()) return commandChoice(flags)
    if (flags.jar != null) return TargetChoice.Chosen(LaunchTarget.Jar(flags.jar, flags.args))
    return mainClassChoice(flags)
}

private fun commandChoice(flags: TargetFlags): TargetChoice {
    if (flags.args.isNotEmpty() || flags.java != null) return TargetChoice.Invalid(LaunchText.ARG_AND_JAVA_NEED_JAR)
    return TargetChoice.Chosen(LaunchTarget.Command(flags.command))
}

private fun mainClassChoice(flags: TargetFlags): TargetChoice {
    val classpath = flags.classpath ?: return TargetChoice.Invalid(LaunchText.CLASSPATH_WITH_MAIN)
    val main = flags.main ?: return TargetChoice.Invalid(LaunchText.CLASSPATH_WITH_MAIN)
    return TargetChoice.Chosen(LaunchTarget.MainClass(classpath, main, flags.args))
}
