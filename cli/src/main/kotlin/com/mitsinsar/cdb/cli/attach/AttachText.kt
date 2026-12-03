package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.launch.LaunchText

internal object AttachText {
    const val HELP = "Load the cdb agent into a running app, found by name or pid."
    const val EXAMPLE = "Example: cdb attach MyApp"
    const val APP_HELP = "The JVM to attach to, by name or pid."
    const val APP_OPTION_HELP = APP_HELP
    const val NAME_HELP = "Name the app shows in cdb devices."
    const val AGENT_HELP = LaunchText.AGENT_HELP
    const val DYNAMIC_AGENT_NOTE =
        "On JDK 21 and newer the app prints a warning about a dynamically loaded agent; that is expected. " +
            "Starting the app with -XX:+EnableDynamicAgentLoading hides it."
    const val BOTH_APP_FORMS = "Give the app once: as cdb attach <app> or as -a <app>, not both."

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
    ): String =
        "How long to wait for the attach and for the agent's answer, $format. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun attaching(appLabel: String): String = "Attaching to $appLabel…"

    fun attached(appLabel: String): String = "Attached to $appLabel."

    fun alreadyAttached(appLabel: String): String = "$appLabel already has the cdb agent."

    fun agentPathHasEquals(path: String): String =
        "The agent jar path $path contains \"=\", which the JVM reads as the start of the agent's options. " +
            "Move the jar to a path without one, or give another with --agent."

    fun argumentsTooLong(bytes: Int): String =
        "The agent jar path and the agent's settings come to $bytes bytes, " +
            "over the JVM's limit of $ATTACH_ARGUMENT_MAX_BYTES. Use a shorter agent path, CDB_HOME or --name."
}
