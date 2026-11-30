package dev.cdb.cli.attach

import dev.cdb.cli.text.quoted

internal object AttachTargetText {
    const val NO_APP = "Name the app to attach to: cdb attach <name or pid>."
    private const val PICK_ONE = "Pick one: cdb attach <pid>."
    private const val NO_OTHER_JVM = "No other JVM of yours is running."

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

    private fun attachable(labels: List<String>): String {
        if (labels.isEmpty()) return NO_OTHER_JVM
        return "Attachable: ${labels.joinToString(", ")}."
    }
}
