package com.mitsinsar.cdb.cli.launch.bundle

import java.nio.file.Path

internal object BundleText {
    const val MODULAR_APP = "This app is a modular app (app.mainmodule), which cdb cannot launch from its jars yet."
    const val NO_MAIN_CLASS = "The launch config has no app.mainclass, so there is no class to start."

    fun noLaunchConfig(root: Path): String =
        "$root looks like a packaged app but has no single launch config (.cfg) in its app folder, " +
            "or several and none named after the app."

    fun installer(path: String): String =
        "$path is an installer, not an app. Install the app, then give cdb the installed app: " +
            "cdb launch <MyApp.app or app folder>."
}
