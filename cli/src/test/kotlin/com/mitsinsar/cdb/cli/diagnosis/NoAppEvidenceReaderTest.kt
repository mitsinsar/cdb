package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.AttachableJvm
import com.mitsinsar.cdb.cli.attach.JvmListing
import com.mitsinsar.cdb.cli.attach.attachableJvmOf
import com.mitsinsar.cdb.cli.launchrecord.LaunchRecord
import com.mitsinsar.cdb.cli.launchrecord.sampleRecord
import com.mitsinsar.cdb.client.discovery.SweptApps
import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val OWN_PID = 1L
private const val BRIEF_MS = 50L
private const val GENEROUS_MS = 10_000L
private const val NOTES_PID = 4812L
private val NOW: Instant = Instant.parse("2026-12-05T10:30:00Z")
private val NOTHING_SWEPT = SweptApps(live = emptyList(), removedCount = 0)

class NoAppEvidenceReaderTest {
    private val notes = attachableJvmOf(NOTES_PID, "/apps/Notes.jar")

    private val sources =
        NoAppSources(
            listLaunches = { emptyList() },
            listJvms = { JvmListing.Listed(emptyList()) },
            isAlive = { false },
            readErrorLine = { _ -> null },
            nowMs = { NOW.toEpochMilli() },
            zone = ZoneOffset.UTC,
            ownPid = OWN_PID,
            listingTimeoutMs = GENEROUS_MS,
        )

    @Test
    fun `leaves out cdb gradle and ide processes`() {
        val listed =
            listOf(
                notes,
                attachableJvmOf(2, "com.mitsinsar.cdb.cli.MainKt mcp"),
                attachableJvmOf(3, "org.gradle.launcher.daemon.bootstrap.GradleDaemon 8.10"),
                attachableJvmOf(
                    7,
                    "worker.org.gradle.process.internal.worker.GradleWorkerMain 'Gradle Test Executor 1'",
                ),
                attachableJvmOf(4, "com.intellij.idea.Main"),
                attachableJvmOf(5, "org.jetbrains.idea.maven.server.RemoteMavenServer36"),
                attachableJvmOf(6, "org.jetbrains.kotlin.daemon.KotlinCompileDaemon --daemon-runFilesPath"),
                attachableJvmOf(8, "org.jetbrains.jps.cmdline.Launcher /idea/lib/jps-builders.jar"),
                attachableJvmOf(OWN_PID, "/apps/Other.jar"),
            )

        val evidence = readerOf(sources.copy(listJvms = { JvmListing.Listed(listed) })).read(NOTHING_SWEPT)

        assertEquals(listOf(notes), evidence.jvms)
    }

    @Test
    fun `leaves out a java app that already has a port file`() {
        val swept = SweptApps(live = listOf(samplePortFile(pid = NOTES_PID, name = "Notes")), removedCount = 0)

        val evidence = readerOf(sources.copy(listJvms = { JvmListing.Listed(listOf(notes)) })).read(swept)

        assertEquals(emptyList<AttachableJvm>(), evidence.jvms)
    }

    @Test
    fun `leaves the listing out when it is unavailable`() {
        val evidence = readerOf(sources.copy(listJvms = { JvmListing.AttachUnavailable })).read(NOTHING_SWEPT)

        assertEquals(emptyList<AttachableJvm>(), evidence.jvms)
    }

    @Test
    fun `leaves the listing out when it fails`() {
        val evidence = readerOf(sources.copy(listJvms = { error("attach failed") })).read(NOTHING_SWEPT)

        assertEquals(emptyList<AttachableJvm>(), evidence.jvms)
    }

    @Test
    fun `does not wait past the listing bound`() {
        val release = CountDownLatch(1)
        val blocking =
            sources.copy(
                listJvms = {
                    JvmListing.Listed(listOf(notes)).also { release.await(GENEROUS_MS, TimeUnit.MILLISECONDS) }
                },
                listingTimeoutMs = BRIEF_MS,
            )

        val startedNs = System.nanoTime()
        val evidence = readerOf(blocking).read(NOTHING_SWEPT)
        val waitedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNs)
        release.countDown()

        assertTrue(evidence.jvms.isEmpty() && waitedMs < GENEROUS_MS, "Waited $waitedMs ms for ${evidence.jvms}")
    }

    @Test
    fun `counts removed port files`() {
        val evidence = readerOf(sources).read(SweptApps(live = emptyList(), removedCount = 3))

        assertEquals(3, evidence.removedStale)
    }

    @Test
    fun `reads the last launch with its start time and error line when it exited`() {
        val record = recordStartedAt("2026-12-05T10:25:00Z")
        val withError = sources.copy(listLaunches = { listOf(record) }, readErrorLine = { _ -> "Error: boom" })

        val evidence = readerOf(withError).read(NOTHING_SWEPT)

        val expected =
            ExitedLaunch(
                name = record.name,
                startedAtMs = Instant.parse("2026-12-05T10:25:00Z").toEpochMilli(),
                startedTime = "10:25",
                logFile = checkNotNull(record.logFile),
                errorLine = "Error: boom",
            )
        assertEquals(listOf(expected), evidence.launches)
    }

    @Test
    fun `leaves out the last launch while it is still running`() {
        val running = recordStartedAt("2026-12-05T10:25:00Z")
        val exited = recordStartedAt("2026-12-05T10:20:00Z").copy(launchId = "launch-0", pid = 7)
        val stillRunning =
            sources.copy(listLaunches = { listOf(running, exited) }, isAlive = { pid ->
                pid ==
                    running.pid
            })

        val evidence = readerOf(stillRunning).read(NOTHING_SWEPT)

        assertEquals(emptyList<ExitedLaunch>(), evidence.launches)
    }

    private fun recordStartedAt(startedAt: String): LaunchRecord = sampleRecord().copy(startedAt = startedAt)

    private fun readerOf(readerSources: NoAppSources): NoAppEvidenceReader = NoAppEvidenceReader(readerSources)
}
