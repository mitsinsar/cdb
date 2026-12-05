package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.JvmListing
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import java.nio.file.Path
import java.time.ZoneId

internal data class NoAppSources(
    val listLaunches: () -> List<LaunchRecord>,
    val listJvms: () -> JvmListing,
    val isAlive: (Long) -> Boolean,
    val readErrorLine: (Path) -> String?,
    val nowMs: () -> Long,
    val zone: ZoneId,
    val ownPid: Long,
    val listingTimeoutMs: Long,
)
