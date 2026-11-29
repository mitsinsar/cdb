package dev.cdb.cli

internal object AgentErrorText {
    fun tokenRefused(appLabel: String): String =
        "$appLabel refused the token from its port file. Restart the app so it writes a new one."

    fun unsupportedVersion(
        appLabel: String,
        agentProtocolVersion: Int,
        cliProtocolVersion: Int,
    ): String =
        "$appLabel speaks protocol version $agentProtocolVersion, but this cdb speaks version $cliProtocolVersion. " +
            "Use a cdb that matches the agent in the app."

    fun requestRejected(
        appLabel: String,
        reason: String,
    ): String = "$appLabel rejected the request: $reason"

    fun agentTimedOut(
        appLabel: String,
        reason: String,
    ): String = "$appLabel did not finish in time: $reason"

    fun agentFailed(
        appLabel: String,
        reason: String,
    ): String = "The cdb agent in $appLabel failed: $reason"

    fun unexpectedResult(appLabel: String): String =
        "$appLabel sent a kind of result this command does not expect. " +
            "Check that cdb and the agent are the same version."

    fun agentTooOld(
        appLabel: String,
        commandName: String,
    ): String = "The agent in $appLabel is older and doesn't support $commandName; relaunch it with cdb launch"
}
