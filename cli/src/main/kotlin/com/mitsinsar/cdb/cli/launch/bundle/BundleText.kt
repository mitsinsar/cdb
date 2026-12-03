package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.Path

internal object BundleText {
    const val MODULAR_APP = "This app is a modular app (app.mainmodule), which cdb cannot launch from its jars yet."
    const val NO_MAIN_CLASS = "The launch config has no app.mainclass, so there is no class to start."

    fun noLaunchConfig(root: Path): String =
        "$root looks like a packaged app but has no single launch config (.cfg) in its app folder, " +
            "or several and none named after the app."

    fun unreadableConfig(
        configFile: Path,
        reason: String,
    ): String = "Cannot read the launch config $configFile: $reason"

    fun invalidConfig(
        configFile: Path,
        problem: String,
    ): String = "$configFile: $problem"

    fun jdkTooOld(
        versions: BundleJavaVersions,
        javaFlag: String?,
    ): String =
        "${versions.appName} was built for Java ${versions.appMajor}; ${versions.java} is Java ${versions.jdkMajor}. " +
            newerJdkRemedy(javaFlag)

    fun unknownAppJava(appName: String): String =
        "$appName's runtime does not say which Java it was built for, so cdb cannot check the JDK runs it. " +
            "Going ahead."

    fun unknownJdkJava(
        versions: BundleJavaVersions,
        javaFlag: String?,
    ): String =
        "Cannot read which Java ${versions.java} is, so cdb cannot check it runs ${versions.appName}, " +
            "built for Java ${versions.appMajor}. Going ahead. " +
            checkJdkRemedy(javaFlag)

    fun notWithBundle(flag: String): String =
        "A packaged app cannot be combined with $flag: cdb runs the app's own jars and main class " +
            "from its launch config."

    fun bundleAlone(
        commandName: String,
        argsName: String,
    ): String = "Give a packaged app alone in $commandName; pass arguments to the app with $argsName."

    fun installer(path: String): String =
        "$path is an installer, not an app. Install the app, then give cdb the installed app: " +
            "cdb launch <MyApp.app or app folder>."
}

private fun newerJdkRemedy(javaFlag: String?): String {
    if (javaFlag == null) return "Set JAVA_HOME to a newer JDK."
    return "Give a newer JDK with $javaFlag."
}

private fun checkJdkRemedy(javaFlag: String?): String {
    if (javaFlag == null) return "Set JAVA_HOME to the JDK to check it."
    return "Give the JDK with $javaFlag or set JAVA_HOME to check it."
}
