package com.mitsinsar.cdb.cli.attach

import java.nio.file.Path

internal object AttachOutcomeText {
    fun targetTooOld(
        appLabel: String,
        targetJavaVersion: Int,
        agentJavaRelease: Int,
    ): String =
        "$appLabel runs Java $targetJavaVersion, and the cdb agent needs Java $agentJavaRelease or newer. " +
            "Run the app on a newer JDK."

    fun noPortFile(
        appLabel: String,
        appsFolder: Path,
    ): String =
        "Loaded the agent into $appLabel, but it wrote no port file in $appsFolder. " +
            "It may already be running in this app under another cdb home (CDB_HOME), or it failed to start: " +
            "look for a line starting with \"cdb:\" in the app's error output."

    fun existingAgentSilent(
        appLabel: String,
        reason: String,
    ): String =
        "$appLabel already has a cdb agent, but it did not answer: $reason. " +
            "cdb does not load a second one. Check that the app is not frozen."

    fun attachNotFinished(
        appLabel: String,
        timeoutText: String,
    ): String =
        "Attaching to $appLabel did not finish within $timeoutText. " +
            "The JVM may be busy or paused in a debugger, and the agent may still load: run cdb devices."

    fun agentSilentInTime(
        appLabel: String,
        timeoutText: String,
    ): String = "The agent in $appLabel did not answer within $timeoutText. It may still come up: run cdb devices."

    fun noJdkAttach(javaHome: String?): String =
        "This cdb runs on $javaHome, which has no jdk.attach module, so it cannot attach. " +
            "Point JAVA_HOME at a full JDK and run cdb again."
}
