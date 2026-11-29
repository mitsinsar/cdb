package dev.cdb.cli.launch

internal object LaunchText {
    fun packagedApp(path: String): String =
        "$path looks like a packaged app. Packaged apps usually ship a runtime without the " +
            "java.instrument module, so the agent cannot load into them. " +
            "Run the app's jar instead: cdb launch --jar <app.jar>."

    fun agentPathHasQuote(path: String): String =
        "The agent jar path $path contains a double quote, which cannot be passed to the JVM safely. " +
            "Move the jar to a path without one, or give another with --agent."
}
