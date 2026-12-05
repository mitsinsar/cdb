package com.mitsinsar.cdb.cli.quit

import com.mitsinsar.cdb.cli.DurationText
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.text.countText
import com.mitsinsar.cdb.protocol.discovery.PortFile

internal object QuitText {
    const val HELP =
        "Ask an app to close its windows, as a user would, and wait for it to exit. " +
            "It stops the app only when asked to force it."
    const val EXAMPLE = "Example: cdb quit -a MyApp --timeout 20s\n\nExample: cdb quit --force"
    const val FORCE_HELP =
        "If the app keeps running after its windows closed, or is still running at the timeout, " +
            "stop it as kill does: ask it to quit, then force it."

    fun timeoutHelp(
        defaultMillis: Long,
        format: String,
    ): String = "How long to wait for the app to exit, $format. Default: ${DurationText.of(defaultMillis)}."

    fun quit(appLabel: String): String = "$appLabel quit."

    fun forced(
        appLabel: String,
        closedWindows: Int?,
    ): String {
        val windows = closedWindows?.let { count -> countText(count, "window", "windows") } ?: "the windows"
        return "Closed $windows of $appLabel; it kept running, so cdb stopped it."
    }

    fun forcedAtTimeout(
        appLabel: String,
        timeoutText: String,
    ): String = "$appLabel was still running after $timeoutText, so cdb stopped it."

    fun noWindow(
        app: PortFile,
        names: QuitNames,
    ): String =
        "${labelOf(app)} has no open window to close, so it cannot be asked to quit the way a user would. " +
            "Stop it with ${names.kill}${names.target(app.pid)}."

    fun stillRunning(
        app: PortFile,
        timeoutText: String,
        names: QuitNames,
    ): String {
        val target = names.target(app.pid)
        return "${labelOf(app)} is still running $timeoutText after its windows were asked to close. " +
            "It may be asking something, such as whether to save: run ${names.dump}$target to see. " +
            "${names.kill}$target stops it, and so does ${names.force}, even then."
    }

    fun keptRunning(
        app: PortFile,
        names: QuitNames,
    ): String {
        val target = names.target(app.pid)
        return "All windows of ${labelOf(app)} closed; the app keeps running " +
            "(it may live in the menu bar, or still be shutting down). " +
            "Use ${names.kill}$target, or ${names.force}$target."
    }

    fun waiting(appLabel: String): String = "Waiting for $appLabel to exit…"
}
