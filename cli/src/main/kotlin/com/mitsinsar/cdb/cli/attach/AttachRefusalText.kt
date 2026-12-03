package com.mitsinsar.cdb.cli.attach

private const val START_WITH_LAUNCH = "Start it with cdb launch instead."
private const val AGENT_FAILED_TO_INITIALIZE = "the agent failed to initialize"

internal object AttachRefusalText {
    fun refusal(
        appLabel: String,
        refusal: AttachRefusal,
    ): String =
        when (refusal) {
            AttachRefusal.AttachDisabled -> attachDisabled(appLabel)
            AttachRefusal.DynamicLoadingDisabled -> dynamicLoadingDisabled(appLabel)
            AttachRefusal.NoInstrument -> noInstrument(appLabel)
            AttachRefusal.AgentFailedToInitialize -> otherRefusal(appLabel, AGENT_FAILED_TO_INITIALIZE)
            is AttachRefusal.NotReady -> otherRefusal(appLabel, refusal.reason)
            is AttachRefusal.Other -> otherRefusal(appLabel, refusal.reason)
        }

    private fun attachDisabled(appLabel: String): String =
        "$appLabel does not accept attach: it was started with -XX:+DisableAttachMechanism, " +
            "or it is not a HotSpot JVM. Start it with cdb launch, or add the Gradle plugin com.mitsinsar.cdb."

    private fun dynamicLoadingDisabled(appLabel: String): String =
        "$appLabel does not allow agents loaded after start (-XX:-EnableDynamicAgentLoading). " +
            "Restart it with -XX:+EnableDynamicAgentLoading, or start it with cdb launch."

    private fun noInstrument(appLabel: String): String =
        "$appLabel runs on a Java runtime without the java.instrument module, as packaged apps usually do, " +
            "so the agent cannot load into it. Run the app's jar with cdb launch --jar <app.jar> instead."

    private fun otherRefusal(
        appLabel: String,
        reason: String,
    ): String = "Could not attach to $appLabel: $reason. $START_WITH_LAUNCH"
}
