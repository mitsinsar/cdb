package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.protocol.process.ComposeVersions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InfoPrinterTest {
    @Test
    fun `prints every fact under its label`() {
        val text = InfoPrinter.text(processViewOf(PROCESS_APP, SAMPLE_REPORT))

        assertEquals(
            """
            App       MyApp (pid 4812), agent 0.1.0
            Uptime    3m 12s, since 2026-12-02T14:02:31Z
            Java      21.0.11 (JetBrains s.r.o.), OpenJDK 64-Bit Server VM 21.0.11+1-b1059.1
            System    Mac OS X 15.6 aarch64, 10 processors
            Compose   1.12.2, Skiko 0.150.2
            Heap      212.4 MiB used, 256.0 MiB committed, 4.0 GiB max
            Non-heap  98.1 MiB used, 104.0 MiB committed, no max
            Threads   41 live, 28 daemon, 45 peak
            CPU       3.1% of one processor over the last 0.5s, 18.2s in total
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `says unknown for versions it could not read`() {
        val report = SAMPLE_REPORT.copy(compose = ComposeVersions(compose = null, skiko = null))

        val text = InfoPrinter.text(processViewOf(PROCESS_APP, report))

        assertEquals("Compose   unknown, Skiko unknown", text.lines()[4])
    }

    @Test
    fun `says no max for an undefined max`() {
        val text = InfoPrinter.text(processViewOf(PROCESS_APP, SAMPLE_REPORT))

        assertEquals("Non-heap  98.1 MiB used, 104.0 MiB committed, no max", text.lines()[6])
    }

    @Test
    fun `says unknown for cpu the platform did not give`() {
        val report = SAMPLE_REPORT.copy(cpu = SAMPLE_REPORT.cpu.copy(totalMs = null, sampleCpuNs = null))

        val text = InfoPrinter.text(processViewOf(PROCESS_APP, report))

        assertEquals("CPU       unknown of one processor over the last 0.5s, unknown in total", text.lines()[8])
    }

    @Test
    fun `says unknown for a property the app removed`() {
        val report = SAMPLE_REPORT.copy(runtime = SAMPLE_RUNTIME.copy(javaVendor = null, osVersion = null))

        val lines = InfoPrinter.text(processViewOf(PROCESS_APP, report)).lines()

        assertEquals(
            listOf(
                "Java      21.0.11 (unknown), OpenJDK 64-Bit Server VM 21.0.11+1-b1059.1",
                "System    Mac OS X unknown aarch64, 10 processors",
            ),
            lines.subList(2, 4),
        )
    }

    @Test
    fun `adds the thread dump after an empty line`() {
        val report = SAMPLE_REPORT.copy(threadDump = listOf(WORKER_THREAD))

        val lines = InfoPrinter.text(processViewOf(PROCESS_APP, report)).lines()

        assertEquals(
            listOf(
                "",
                "\"worker-1\" blocked on java.lang.Object@1a2b3c owned by \"main\"",
                "    at com.example.Store.save(Store.kt:42)",
            ),
            lines.drop(9),
        )
    }
}
