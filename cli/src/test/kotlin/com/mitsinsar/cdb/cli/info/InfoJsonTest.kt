package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.process.ComposeVersions
import com.mitsinsar.cdb.protocol.process.CpuSample
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InfoJsonTest {
    @Test
    fun `writes every field`() {
        val json = InfoJson.json(processViewOf(PROCESS_APP, SAMPLE_REPORT)).toJsonText()

        assertEquals(
            "{\"name\":\"MyApp\",\"pid\":4812,\"agentVersion\":\"0.1.0\"," +
                "\"uptimeMs\":192000,\"startedAt\":\"2026-12-02T14:02:31Z\"," +
                "\"java\":{\"version\":\"21.0.11\",\"vendor\":\"JetBrains s.r.o.\"," +
                "\"vmName\":\"OpenJDK 64-Bit Server VM\",\"vmVersion\":\"21.0.11+1-b1059.1\"," +
                "\"vmVendor\":\"JetBrains s.r.o.\"}," +
                "\"system\":{\"name\":\"Mac OS X\",\"version\":\"15.6\",\"arch\":\"aarch64\",\"processors\":10}," +
                "\"compose\":{\"version\":\"1.12.2\",\"skikoVersion\":\"0.150.2\"}," +
                "\"memory\":{\"heap\":{\"usedBytes\":222716723,\"committedBytes\":268435456,\"maxBytes\":4294967296}," +
                "\"nonHeap\":{\"usedBytes\":102865100,\"committedBytes\":109051904,\"maxBytes\":null}}," +
                "\"threads\":{\"live\":41,\"daemon\":28,\"peak\":45}," +
                "\"cpu\":{\"recentPercent\":3.1,\"sampleMs\":500,\"totalMs\":18200}}",
            json,
        )
    }

    @Test
    fun `writes null for what is unknown`() {
        val report =
            SAMPLE_REPORT.copy(
                runtime = SAMPLE_RUNTIME.copy(javaVendor = null),
                compose = ComposeVersions(compose = null, skiko = null),
                cpu = CpuSample(totalMs = null, sampleCpuNs = null, sampleWallNs = 500_000_000L),
            )

        val json = InfoJson.json(processViewOf(PROCESS_APP, report)).toJsonText()

        listOf(
            "\"vendor\":null",
            "\"compose\":{\"version\":null,\"skikoVersion\":null}",
            "\"cpu\":{\"recentPercent\":null,\"sampleMs\":500,\"totalMs\":null}",
        ).forEach { expected -> assertTrue(expected in json, "$expected not in $json") }
    }

    @Test
    fun `adds the thread dump only when there is one`() {
        val withDump = SAMPLE_REPORT.copy(threadDump = listOf(EVENT_THREAD))

        val json = InfoJson.json(processViewOf(PROCESS_APP, withDump)).toJsonText()
        val jsonWithoutDump = InfoJson.json(processViewOf(PROCESS_APP, SAMPLE_REPORT)).toJsonText()

        assertEquals(
            ",\"threadDump\":[{\"id\":23,\"name\":\"AWT-EventQueue-0\",\"state\":\"waiting\",\"isDaemon\":false," +
                "\"isEventThread\":true,\"lock\":\"java.util.concurrent.CountDownLatch\$Sync@5e2de80c\"," +
                "\"lockOwner\":null," +
                "\"frames\":[\"java.base@21.0.11/jdk.internal.misc.Unsafe.park(Native Method)\"]," +
                "\"isStackCut\":true}]}",
            json.substringAfter("\"totalMs\":18200}"),
        )
        assertFalse("threadDump" in jsonWithoutDump)
    }
}
