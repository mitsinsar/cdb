package com.mitsinsar.cdb.cli.launch

internal const val DEFAULT_LAUNCH_TIMEOUT_MS = 30_000L
internal const val GRADLE_LAUNCH_TIMEOUT_MS = 300_000L

internal fun defaultLaunchTimeoutMs(target: LaunchTarget): Long =
    when (target) {
        is LaunchTarget.Gradle -> {
            GRADLE_LAUNCH_TIMEOUT_MS
        }

        is LaunchTarget.Jar, is LaunchTarget.MainClass, is LaunchTarget.Command, is LaunchTarget.Bundle -> {
            DEFAULT_LAUNCH_TIMEOUT_MS
        }
    }
