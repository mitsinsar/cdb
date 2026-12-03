package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.text.quoted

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
        return withAttachable(unmatched, labels)
    }

    fun several(
        query: String,
        labels: List<String>,
    ): String = "Several JVMs are named ${quoted(query)}: ${labels.joinToString(", ")}. $PICK_ONE"

    fun notJvm(
        pid: Long,
        labels: List<String>,
    ): String {
        val refusal = "Process $pid is not a JVM of yours that cdb can see, so cdb does not attach to it."
        return withAttachable(refusal, labels)
    }

    fun noSuchPid(pid: Long): String = "No process with pid $pid is running."

    fun anotherUser(
        appLabel: String,
        processUser: String,
        ownUser: String,
    ): String =
        "$appLabel belongs to the user $processUser, and cdb runs as $ownUser. " +
            "The JDK attaches only to JVMs of the same user: run cdb as $processUser."

    private fun withAttachable(
        sentence: String,
        labels: List<String>,
    ): String {
        if (labels.isEmpty()) return "$sentence $NO_OTHER_JVM"
        return "$sentence ${attachable(labels)} $PICK_ONE"
    }

    private fun attachable(labels: List<String>): String {
        if (labels.isEmpty()) return NO_OTHER_JVM
        return "Attachable: ${labels.joinToString(", ")}."
    }
}
