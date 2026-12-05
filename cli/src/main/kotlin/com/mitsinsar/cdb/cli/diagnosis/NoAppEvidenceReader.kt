package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.AttachableJvm
import com.mitsinsar.cdb.cli.attach.Bounded
import com.mitsinsar.cdb.cli.attach.JvmListing
import com.mitsinsar.cdb.cli.attach.jvmsOrEmpty
import com.mitsinsar.cdb.cli.attach.runWithin
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.startedInstantOrNull
import com.mitsinsar.cdb.client.discovery.SweptApps
import java.nio.file.Path
import java.time.Instant
import java.time.format.DateTimeFormatter

private const val STARTED_TIME_PATTERN = "HH:mm"

internal class NoAppEvidenceReader(
    private val sources: NoAppSources,
) {
    private val startedTimeFormat = DateTimeFormatter.ofPattern(STARTED_TIME_PATTERN).withZone(sources.zone)

    fun read(swept: SweptApps): NoAppEvidence =
        NoAppEvidence(
            launches = listOfNotNull(lastLaunchIfExited()),
            jvms = jvmsWithoutAgent(listJvmsWithinBound(), presenceOf(swept)),
            removedStale = swept.removedCount,
            nowMs = sources.nowMs(),
        )

    private fun lastLaunchIfExited(): ExitedLaunch? {
        val last = sources.listLaunches().firstOrNull() ?: return null
        if (sources.isAlive(last.pid)) return null
        val logFile = last.logFile ?: return null
        val startedAt = startedInstantOrNull(last) ?: return null
        return exitedLaunchOf(last, startedAt, logFile)
    }

    private fun exitedLaunchOf(
        record: LaunchRecord,
        startedAt: Instant,
        logFile: String,
    ): ExitedLaunch =
        ExitedLaunch(
            name = record.name,
            startedAtMs = startedAt.toEpochMilli(),
            startedTime = startedTimeFormat.format(startedAt),
            logFile = logFile,
            errorLine = sources.readErrorLine(Path.of(logFile)),
        )

    private fun listJvmsWithinBound(): List<AttachableJvm> =
        when (val bounded = runWithin(sources.listingTimeoutMs, ::listJvmsOrUnavailable)) {
            is Bounded.Finished -> jvmsOrEmpty(bounded.value)
            Bounded.TimedOut -> emptyList()
        }

    private fun listJvmsOrUnavailable(): JvmListing =
        // The diagnosis only adds to a no-app failure, so a failing listing must never replace that failure.
        runCatching(sources.listJvms).getOrDefault(JvmListing.AttachUnavailable)

    private fun presenceOf(swept: SweptApps): AgentPresence =
        AgentPresence(sources.ownPid, swept.live.map { app -> app.pid }.toSet())
}
