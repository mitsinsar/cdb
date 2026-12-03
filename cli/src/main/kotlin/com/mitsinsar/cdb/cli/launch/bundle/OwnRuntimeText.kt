package com.mitsinsar.cdb.cli.launch.bundle

internal const val OWN_RUNTIME_FLAG = "--own-runtime"

internal object OwnRuntimeText {
    fun needsBundle(ownRuntime: String): String =
        "$ownRuntime starts a packaged app's own launcher, so it needs a packaged app to launch."

    fun noInstrument(
        appName: String,
        ownRuntime: String,
    ): String =
        "$appName's runtime has no java.instrument, so the agent cannot load into it. " +
            "Run it on a full JDK: drop $ownRuntime."

    fun notWithOwnRuntime(
        flag: String,
        ownRuntime: String,
    ): String =
        "$flag cannot be combined with $ownRuntime: the app's own launcher starts its JVM, " +
            "and cdb only loads the agent into it afterwards. Drop $flag, or drop $ownRuntime " +
            "to run the app on a full JDK."
}
