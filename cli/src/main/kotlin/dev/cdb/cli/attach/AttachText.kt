package dev.cdb.cli.attach

import dev.cdb.cli.DurationText
import dev.cdb.cli.launch.LaunchText
import dev.cdb.cli.text.quoted

internal object AttachText {
    const val HELP = "Load the cdb agent into a running app, found by name or pid."
    const val EXAMPLE = "Example: cdb attach MyApp"
    const val APP_HELP = "The JVM to attach to, by name or pid."
    const val NAME_HELP = "Name the app shows in cdb devices."
    const val AGENT_HELP = LaunchText.AGENT_HELP
    const val DYNAMIC_AGENT_NOTE =
        "On JDK 21 and newer the app prints a warning about a dynamically loaded agent; that is expected. " +
            "Starting the app with -XX:+EnableDynamicAgentLoading hides it."
    const val NO_APP = "Name the app to attach to: cdb attach <name or pid>."
    const val BOTH_APP_FORMS = "Give the app once: as cdb attach <app> or as -a <app>, not both."
    private const val PICK_ONE = "Pick one: cdb attach <pid>."
    private const val NO_OTHER_JVM = "No other JVM of yours is running."

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
    ): String =
        "How long to wait for the attach and for the agent's answer, $format. " +
            "Default: ${DurationText.of(defaultMillis)}."

    fun noApp(labels: List<String>): String = "$NO_APP ${attachable(labels)}"

    fun noMatch(
        query: String,
        labels: List<String>,
    ): String {
        val unmatched = "No running JVM is named ${quoted(query)} or has that pid."
        if (labels.isEmpty()) return "$unmatched $NO_OTHER_JVM"
        return "$unmatched ${attachable(labels)} $PICK_ONE"
    }

    fun several(
        query: String,
        labels: List<String>,
    ): String = "Several JVMs are named ${quoted(query)}: ${labels.joinToString(", ")}. $PICK_ONE"

    fun noSuchPid(pid: Long): String = "No process with pid $pid is running."

    fun anotherUser(
        appLabel: String,
        processUser: String,
        ownUser: String,
    ): String =
        "$appLabel belongs to the user $processUser, and cdb runs as $ownUser. " +
            "The JDK attaches only to JVMs of the same user: run cdb as $processUser."

    fun agentPathHasEquals(path: String): String =
        "The agent jar path $path contains \"=\", which the JVM reads as the start of the agent's options. " +
            "Move the jar to a path without one, or give another with --agent."

    fun argumentsTooLong(bytes: Int): String =
        "The agent jar path and the agent's settings come to $bytes bytes, " +
            "over the JVM's limit of $ATTACH_ARGUMENT_MAX_BYTES. Use a shorter agent path, CDB_HOME or --name."

    private fun attachable(labels: List<String>): String {
        if (labels.isEmpty()) return NO_OTHER_JVM
        return "Attachable: ${labels.joinToString(", ")}."
    }
}
