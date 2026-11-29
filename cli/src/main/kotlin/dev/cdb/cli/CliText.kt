package dev.cdb.cli

internal object CliText {
    const val CDB_HELP = "Inspect and drive Compose Desktop apps. Example: cdb --json devices"
    const val APP_OPTION_HELP = "App to act on, by name or pid. Not needed when only one app is running."
    const val JSON_OPTION_HELP = "Print the result as JSON, for scripts."
    const val DEVICES_HELP = "List running apps that have the cdb agent."
    const val DEVICES_EXAMPLE = "Example: cdb devices"
    const val DUMP_HELP = "Print the UI tree of the app's windows."
    const val DUMP_EXAMPLE = "Example: cdb dump --compact --filter Settings --max-depth 4"
    const val COMPACT_OPTION_HELP = "Print a short tree for reading: named nodes only, one per line."
    const val FILTER_OPTION_HELP =
        "Keep only nodes whose name, test tag or value contains this text (any case), and their ancestors."
    const val MAX_DEPTH_RULE = "cut nodes deeper than this, counting the window root as 1."
    const val MAX_DEPTH_OPTION_HELP = "With --compact, $MAX_DEPTH_RULE"
    const val MCP_HELP = "Serve the cdb tools to AI agents over MCP, on stdin and stdout."
    const val MCP_EXAMPLE = "Example: claude mcp add cdb -- cdb mcp"
    const val COMPACT_WITH_JSON = "--compact prints text, so it cannot be combined with --json."
    const val MAX_DEPTH_NEEDS_COMPACT = "--max-depth applies to the compact tree: use --compact."
    const val MAX_DEPTH_WITH_JSON =
        "--max-depth shortens the compact text; it does not apply to --json. Use --filter to narrow JSON."
    const val FILTER_NEEDS_COMPACT_OR_JSON = "--filter applies to the compact tree or to JSON: use --compact or --json."
    const val WINDOW_OPTION_HELP =
        "Window to act on, by title or by index. A number is an index. All windows by default."
    const val CONNECTION_CLOSED = "the agent closed the connection"
    const val TEST_TAGS_UNAVAILABLE = "Test tags are not available for this Compose version, so the dump shows none."
    const val PARTIAL_TREE =
        "Warning: the tree was too large or the app too busy to read it all in time, so this dump is partial. " +
            "Select one window with -w, or retry."
    private const val PICK_AN_APP = "Pick one with -a <name or pid>."

    fun noNodeMatches(filter: String): String = "No element contains \"$filter\" in its name, test tag or value."

    fun unresponsiveApp(
        name: String,
        pid: Long,
        reason: String,
    ): String = "Warning: ${appLabel(name, pid)} did not answer: $reason. Listing it without a window count."

    fun appLabel(
        name: String,
        pid: Long,
    ): String = "$name (pid $pid)"

    fun noMatchingApp(
        query: String,
        runningLabels: List<String>,
    ): String =
        "No running app is named \"$query\" or has that pid. " +
            "Running: ${runningLabels.joinToString(", ")}. $PICK_AN_APP"

    fun severalAppsRunning(runningLabels: List<String>): String =
        "Several apps are running: ${runningLabels.joinToString(", ")}. $PICK_AN_APP"

    fun unreachableApp(
        appLabel: String,
        reason: String,
    ): String =
        "Could not reach $appLabel: $reason. " +
            "Check that the app is still running; cdb devices lists the apps that answer."

    fun invalidResponse(reason: String): String = "the agent sent a response that could not be read: $reason"

    fun unexpectedResponseId(
        expected: Long,
        actual: Long,
    ): String = "the agent answered request $actual instead of request $expected"

    fun connectionFailed(reason: String): String = "could not talk to the agent: $reason"
}
