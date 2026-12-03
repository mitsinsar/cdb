package com.mitsinsar.cdb.cli.launch

import com.mitsinsar.cdb.cli.DurationText

private const val REPEATABLE = "Repeatable."

internal fun repeatable(meaning: String): String = "$meaning $REPEATABLE"

internal object LaunchText {
    const val HELP = "Start an app with the cdb agent loaded and wait until it is ready."
    const val EXAMPLE =
        "Example: cdb launch /Applications/MyApp.app\n\nExample: cdb launch --jar build/compose/jars/MyApp.jar"
    const val COMMAND_MEANING = "a java command line or the app's start script."
    const val COMMAND_HELP =
        "The packaged app to launch: a MyApp.app, an app folder from createDistributable, or a path inside one. " +
            "Or any command to run, after --: $COMMAND_MEANING"
    const val BUNDLE_MEANING =
        "Packaged app to launch: a MyApp.app, or an app folder from createDistributable. " +
            "Runs the app's own jars from its launch config (.cfg) on a JDK, " +
            "or on the app's own runtime with ownRuntime."
    const val JAR_HELP = "Jar to run."
    const val CLASSPATH_HELP = "Classpath to run --main from."
    const val MAIN_HELP = "Main class to run from --classpath."
    const val GRADLE_MEANING = "Run the Gradle project's run task with the agent, through its gradlew."
    const val GRADLE_HELP = "$GRADLE_MEANING The project is --cwd or the current folder."
    const val JAVA_HELP =
        "Java executable for --jar, --main and a packaged app. Default: \$JAVA_HOME/bin/java, else java on PATH."
    const val JVM_ARG_MEANING = "Extra JVM argument."
    const val JVM_ARG_HELP = "$JVM_ARG_MEANING $REPEATABLE"
    const val ENV_MEANING = "Set an environment variable for the app"
    const val ENV_HELP = "$ENV_MEANING, as KEY=VALUE. $REPEATABLE"
    const val UNSET_ENV_HELP = "Remove an environment variable from the app's environment. $REPEATABLE"
    const val CWD_MEANING = "Working directory for the app. Default: the current one."
    const val CWD_HELP =
        "$CWD_MEANING Relative --jar, --classpath, --agent and --data-dir paths are still read from the current one. " +
            "With --gradle, the Gradle project to run instead: the app runs in the task's own working directory, " +
            "and a relative --data-dir is still read from the current one."
    const val NAME_HELP = "Name the app shows in cdb devices (sets cdb.name)."
    const val DATA_DIR_HELP = "Sets the system property cdb.dataDir, for apps that read it."
    const val AGENT_HELP = "Agent jar to load. Default: the one bundled with cdb."
    const val INJECT_HELP = "How to load the agent: javaagent inserts it after java, env sets JDK_JAVA_OPTIONS."
    const val UNTIL_HELP = "When the app counts as ready: agent once its agent is up, window once a window shows."
    const val ATTACH_HELP = "Stay attached: stream the app's output and exit with its exit code."
    const val LOG_HELP = "File for the app's output. Default when detached: <cdb home>/logs/<launch id>.log."
    const val COPY_HELP =
        "Run a packaged app from a copy of its app folder under the cdb home, so rebuilding it in place " +
            "cannot change the running app."
    const val OWN_RUNTIME_HELP =
        "Run a packaged app with its own launcher and runtime, as its users do, and load the agent into it " +
            "after it starts. Needs java.instrument in the app's runtime."
    const val KEEP_ON_FAILURE_HELP = "Leave the app running when it does not become ready in time."
    const val ATTACH_WITH_JSON =
        "--attach streams the app's own output to stdout, so it cannot be combined with --json."
    const val NO_AGENT =
        "No agent jar found next to this cdb. Give one with --agent <cdb-agent.jar>, or reinstall cdb."
    const val NO_NOHUP = "nohup was not found on PATH, so the app may stop when this terminal closes."

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
    ): String = "How long to wait for the app to be ready, $format. Default: ${DurationText.of(defaultMillis)}."

    fun notKeyValue(entry: String): String = "--env $entry is not KEY=VALUE."

    fun packagedApp(path: String): String =
        "$path looks like a packaged app. Packaged apps usually ship a runtime without the " +
            "java.instrument module, so the agent cannot load into them. " +
            "Launch the packaged app instead, and cdb runs it on a full JDK: cdb launch <MyApp.app or app folder>."

    fun agentPathHasQuote(path: String): String =
        "The agent jar path $path contains a double quote, which cannot be passed to the JVM safely. " +
            "Move the jar to a path without one, or give another with --agent."

    fun quoteInJavaOptions(
        label: String,
        value: String,
    ): String =
        "$label $value contains a double quote, which JDK_JAVA_OPTIONS cannot carry. " +
            "Remove it, or start a java command with --inject javaagent."

    fun couldNotStart(
        command: String,
        reason: String,
    ): String = "Could not start $command: $reason"

    fun couldNotWriteLog(
        logFile: String,
        reason: String,
    ): String = "Could not create the log file $logFile: $reason"

    fun unknownStoredValue(
        field: String,
        value: String,
    ): String = "The launch record has $field \"$value\", which this cdb does not know."

    fun couldNotRecord(
        appLabel: String,
        reason: String,
    ): String = "Could not save how $appLabel was launched ($reason), so cdb restart will not work for it."

    fun launchedAppsUnreadable(reason: String): String =
        "Other JVMs of this launch may still be running, because cdb could not look for them. $reason"
}
