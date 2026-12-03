package com.mitsinsar.cdb.cli.launch.bundle

internal object BundleText {
    const val MODULAR_APP = "This app is a modular app (app.mainmodule), which cdb cannot launch from its jars yet."
    const val NO_MAIN_CLASS = "The launch config has no app.mainclass, so there is no class to start."
}
