package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.AttachableJvm

internal data class NoAppEvidence(
    val launches: List<ExitedLaunch>,
    val jvms: List<AttachableJvm>,
    val removedStale: Int,
    val nowMs: Long,
)

internal data class ExitedLaunch(
    val name: String,
    val startedAtMs: Long,
    val startedTime: String,
    val logFile: String,
    val errorLine: String?,
)
