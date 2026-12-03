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
        javaSetting: JavaSetting,
    ): String =
        "${versions.appName} was built for Java ${versions.appMajor}; ${versions.java} is Java ${versions.jdkMajor}. " +
            newerJdkRemedy(javaSetting)

    fun unknownAppJava(appName: String): String =
        "$appName's runtime does not say which Java it was built for, so cdb cannot check the JDK runs it. " +
            "Going ahead."

    fun unknownJdkJava(
        versions: BundleJavaVersions,
        javaSetting: JavaSetting,
    ): String =
        "Cannot read which Java ${versions.java} is, so cdb cannot check it runs ${versions.appName}, " +
            "built for Java ${versions.appMajor}. Going ahead. " +
            checkJdkRemedy(javaSetting)

    fun notWithBundle(flag: String): String =
        "A packaged app cannot be combined with $flag: cdb runs the app's own jars and main class " +
            "from its launch config."

    fun bundleAlone(
        commandName: String,
        argsName: String,
    ): String = "Give a packaged app alone in $commandName; pass arguments to the app with $argsName."

    fun noApp(path: String): String =
        "No app at $path. Give the path of an installed .app or a createDistributable folder."

    fun installer(path: String): String =
        "$path is an installer, not an app. Install the app, then give cdb the installed app: " +
            "cdb launch <MyApp.app or app folder>."
}

private fun newerJdkRemedy(javaSetting: JavaSetting): String =
    when (javaSetting) {
        is JavaSetting.Flag -> "Give a newer JDK with ${javaSetting.name}."
        is JavaSetting.Environment -> "Pass JAVA_HOME of a newer JDK in ${javaSetting.parameter}."
    }

private fun checkJdkRemedy(javaSetting: JavaSetting): String =
    when (javaSetting) {
        is JavaSetting.Flag -> "Give the JDK with ${javaSetting.name} or set JAVA_HOME to check it."
        is JavaSetting.Environment -> "Pass JAVA_HOME of the JDK in ${javaSetting.parameter} to check it."
    }
