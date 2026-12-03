package com.mitsinsar.cdb.integration

import java.nio.file.Path

private const val BROKEN_HOOKS_PROPERTY = "cdb.sample.brokenHooks"
private const val NO_HOOKS_PROPERTY = "cdb.sample.noHooks"

const val BROKEN_HOOK_MESSAGE = "java.lang.IllegalStateException: broken on purpose"
const val DIALOG_LINK = "cdbsample://dialog"

val brokenHooks = SampleAppOptions(systemProperties = mapOf(BROKEN_HOOKS_PROPERTY to "true"))
val noHooks = SampleAppOptions(systemProperties = mapOf(NO_HOOKS_PROPERTY to "true"))

data class SampleLaunch(
    val sample: SampleAppBuild,
    val cdbHome: Path,
    val options: SampleAppOptions = SampleAppOptions(),
)

fun <T> withHookedSample(
    sample: SampleAppBuild,
    cdbHome: Path,
    action: (SampleAppProcess) -> T,
): T = withHookedSample(SampleLaunch(sample, cdbHome), action)

fun <T> withHookedSample(
    launch: SampleLaunch,
    action: (SampleAppProcess) -> T,
): T =
    SampleAppProcess.start(launch.sample, launch.cdbHome, launch.options).use { app ->
        app.awaitReady()
        action(app)
    }
