package com.mitsinsar.cdb.cli.launch.bundle

internal const val OWN_RUNTIME_FLAG = "--own-runtime"

internal object OwnRuntimeText {
    const val NEEDS_BUNDLE =
        "$OWN_RUNTIME_FLAG starts a packaged app's own launcher, so it needs a packaged app to launch."

    fun noInstrument(appName: String): String =
        "$appName's runtime has no java.instrument, so the agent cannot load into it. " +
            "Run it on a full JDK: drop $OWN_RUNTIME_FLAG."

    fun notWithOwnRuntime(flag: String): String =
        "$flag cannot be combined with $OWN_RUNTIME_FLAG: the app's own launcher starts its JVM, " +
            "and cdb only loads the agent into it afterwards. Drop $flag, or drop $OWN_RUNTIME_FLAG " +
            "to run the app on a full JDK."
}
