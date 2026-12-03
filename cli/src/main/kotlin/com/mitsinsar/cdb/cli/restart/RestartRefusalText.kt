package com.mitsinsar.cdb.cli.restart

import java.nio.file.Path

internal object RestartRefusalText {
    fun attached(appLabel: String): String =
        "$appLabel was attached with cdb attach, so cdb does not know how it was started. " +
            "Quit it with cdb quit, start it the way you did, and attach again."

    fun notLaunched(appLabel: String): String =
        "$appLabel was not started by cdb launch: it loaded the agent through the Gradle plugin or -javaagent, " +
            "so cdb does not know how to start it again. Restart it the way you started it, for example ./gradlew run."

    fun recordMissing(
        appLabel: String,
        pid: Long,
        recordFile: Path,
    ): String =
        "$appLabel was started by cdb launch, but its launch record $recordFile is missing, " +
            "so cdb cannot start it the same way. Stop it with cdb kill -a $pid and launch it again."

    fun bundleGone(bundle: String): String =
        "The app recorded at $bundle is no longer there. " +
            "Launch it again with cdb launch, giving the packaged app's new location."

    fun envMissing(
        name: String,
        keys: List<String>,
    ): String {
        val givenAgain = keys.joinToString(" ") { key -> "--env $key=…" }
        return "$name was launched with --env ${keys.joinToString(", ")}, and cdb does not store environment values. " +
            "Give them again: cdb restart -a $name $givenAgain"
    }

    fun envUnexpected(
        keys: List<String>,
        name: String,
    ): String {
        val verb = if (keys.size == 1) "was" else "were"
        return "--env ${keys.joinToString(", ")} $verb not given when $name was launched, " +
            "and restart starts it the same way. Launch it again with cdb launch to change its environment."
    }
}
