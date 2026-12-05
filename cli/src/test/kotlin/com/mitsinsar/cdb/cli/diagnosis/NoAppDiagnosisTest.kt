package com.mitsinsar.cdb.cli.diagnosis

import com.mitsinsar.cdb.cli.attach.AttachableJvm
import com.mitsinsar.cdb.cli.attach.attachableJvmOf
import com.mitsinsar.cdb.cli.selection.DiagnosisKind
import com.mitsinsar.cdb.cli.selection.DiagnosisLine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val NOW_MS = 1_800_000_000_000L
private const val FIVE_MINUTES_MS = 300_000L
private const val ELEVEN_MINUTES_MS = 660_000L

class NoAppDiagnosisTest {
    private val notesLaunch =
        ExitedLaunch(
            name = "Notes",
            startedAtMs = NOW_MS - FIVE_MINUTES_MS,
            startedTime = "10:25",
            logFile = "/home/me/.cdb/logs/notes.log",
            errorLine = null,
        )

    @Test
    fun `names a recent failed launch with its log`() {
        val lines = diagnose(evidenceOf(launches = listOf(notesLaunch)))

        assertEquals(
            listOf(
                DiagnosisLine(
                    DiagnosisKind.FAILED_LAUNCH,
                    "The last launch of Notes (10:25) exited: see its log /home/me/.cdb/logs/notes.log",
                ),
            ),
            lines,
        )
    }

    @Test
    fun `adds the log's error line`() {
        val failing = notesLaunch.copy(errorLine = "Exception in thread \"main\" java.lang.IllegalStateException")

        val lines = diagnose(evidenceOf(launches = listOf(failing)))

        assertEquals(
            "The last launch of Notes (10:25) exited: see its log /home/me/.cdb/logs/notes.log\n" +
                "  Exception in thread \"main\" java.lang.IllegalStateException",
            lines.single().message,
        )
    }

    @Test
    fun `ignores launches older than ten minutes`() {
        val old = notesLaunch.copy(startedAtMs = NOW_MS - ELEVEN_MINUTES_MS)

        val kinds = diagnose(evidenceOf(launches = listOf(old))).map(DiagnosisLine::kind)

        assertEquals(listOf(DiagnosisKind.NOTHING_RUNNING), kinds)
    }

    @Test
    fun `names only the newest recent launch`() {
        val older = notesLaunch.copy(name = "Mail", startedAtMs = NOW_MS - FIVE_MINUTES_MS - 1)

        val lines = diagnose(evidenceOf(launches = listOf(notesLaunch, older)))

        assertEquals(listOf("Notes"), lines.map { line -> line.message.substringAfter("of ").substringBefore(" (") })
    }

    @Test
    fun `names a java app running without the agent`() {
        val lines = diagnose(evidenceOf(jvms = listOf(attachableJvmOf(4812, "com.example.notes.MainKt"))))

        assertEquals(
            listOf(
                DiagnosisLine(
                    DiagnosisKind.WITHOUT_AGENT,
                    "MainKt (pid 4812) is running without the agent: cdb attach 4812",
                ),
            ),
            lines,
        )
    }

    @Test
    fun `counts removed port files`() {
        val lines = diagnose(evidenceOf(removedStale = 2))

        assertEquals(
            DiagnosisLine(DiagnosisKind.STALE_PORT_FILES, "Removed 2 port files of apps that are gone."),
            lines.first(),
        )
    }

    @Test
    fun `counts a single removed port file in the singular`() {
        val lines = diagnose(evidenceOf(removedStale = 1))

        assertEquals(
            DiagnosisLine(DiagnosisKind.STALE_PORT_FILES, "Removed 1 port file of an app that is gone."),
            lines.first(),
        )
    }

    @Test
    fun `suggests launching when nothing is found`() {
        val lines = diagnose(evidenceOf())

        assertEquals(
            listOf(
                DiagnosisLine(DiagnosisKind.NOTHING_RUNNING, "Start an app with cdb launch, or add the Gradle plugin."),
            ),
            lines,
        )
    }

    private fun evidenceOf(
        launches: List<ExitedLaunch> = emptyList(),
        jvms: List<AttachableJvm> = emptyList(),
        removedStale: Int = 0,
    ): NoAppEvidence = NoAppEvidence(launches, jvms, removedStale, NOW_MS)
}
