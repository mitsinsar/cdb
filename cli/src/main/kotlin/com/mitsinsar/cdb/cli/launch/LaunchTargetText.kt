package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.DurationText

private const val NAME_JOINER = " and "
private const val FORM_JOINER = ", "
private const val PACKAGED_APP = "a packaged app"

internal object LaunchTargetText {
    fun oneTarget(names: LaunchTargetNames): String {
        val forms = listOfNotNull(names.gradle, names.bundle).joinToString(FORM_JOINER)
        return "Give exactly one of ${names.jar}, ${names.classpath} with ${names.main}, $forms, or ${names.command}."
    }

    fun classpathWithMain(names: LaunchTargetNames): String =
        "${names.classpath} and ${names.main} go together; give both."

    fun argAndJavaNeedJar(names: LaunchTargetNames): String {
        val extras = listOfNotNull(names.args, names.java).joinToString(NAME_JOINER)
        return "Give $extras only with ${names.jar}, or with ${names.classpath} and ${names.main}."
    }

    fun argMeaning(names: LaunchTargetNames): String {
        val bundle = names.bundle ?: PACKAGED_APP
        return "Argument passed to the app, with ${names.jar}, ${names.main}, ${names.gradle} or $bundle."
    }

    fun taskMeaning(names: LaunchTargetNames): String =
        "JavaExec task to run with ${names.gradle}, as a name or path such as :desktopApp:run. Default: run."

    fun gradleArgMeaning(names: LaunchTargetNames): String =
        "Argument passed to Gradle itself with ${names.gradle}, such as --offline."

    fun timeoutHelp(
        format: String,
        names: LaunchTargetNames,
    ): String =
        "${LaunchText.timeoutHelp(DEFAULT_LAUNCH_TIMEOUT_MS, format)} " +
            "With ${names.gradle}: ${DurationText.of(GRADLE_LAUNCH_TIMEOUT_MS)}."

    fun needsGradle(
        flag: String,
        names: LaunchTargetNames,
    ): String = "Give $flag only with ${names.gradle}."

    fun notWithGradle(
        flag: String,
        names: LaunchTargetNames,
    ): String =
        "${names.gradle} cannot be combined with $flag: Gradle starts the build's own task, " +
            "with the build's Java and the agent from cdb's bundled Gradle plugin."

    fun invalidTask(
        problem: String,
        names: LaunchTargetNames,
    ): String = "${names.task}: $problem"
}
