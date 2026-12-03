package com.mitsinsar.cdb.protocol.response

import com.mitsinsar.cdb.protocol.DecodeResult
import com.mitsinsar.cdb.protocol.process.ThreadState
import com.mitsinsar.cdb.protocol.process.sampleProcessReport
import com.mitsinsar.cdb.protocol.process.sampleReportWithEveryOptionalFieldAbsent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val RUNTIME =
    """{"processors":10,"startTimeMs":1764684151000,"uptimeMs":192000}"""
private const val MEMORY =
    """{"heap":{"usedBytes":1,"committedBytes":2},"nonHeap":{"usedBytes":3,"committedBytes":4}}"""
private const val THREADS = """{"live":1,"daemon":0,"peak":1}"""
private const val CPU = """{"sampleWallNs":500000000}"""

private fun reportText(
    runtime: String = RUNTIME,
    memory: String = MEMORY,
    cpu: String = CPU,
): String = """{"kind":"process","runtime":$runtime,"memory":$memory,"threads":$THREADS,"cpu":$cpu,"compose":{}}"""

private fun rejectionOf(text: String): String = (CommandResultCodec.decode(text) as DecodeResult.Rejected).reason

class ProcessReportCodecTest {
    @Test
    fun `round-trips a full report`() {
        val report = sampleProcessReport()

        val decoded = CommandResultCodec.decode(CommandResultCodec.encode(report))

        assertEquals(DecodeResult.Decoded(report), decoded)
    }

    @Test
    fun `round-trips a report with every optional field absent`() {
        val report = sampleReportWithEveryOptionalFieldAbsent()

        val encoded = CommandResultCodec.encode(report)

        assertFalse(encoded.contains("null"), encoded)
        assertEquals(DecodeResult.Decoded(report), CommandResultCodec.decode(encoded))
    }

    @Test
    fun `leaves out the thread dump when it was not asked`() {
        val report = sampleProcessReport().copy(threadDump = null)

        val encoded = CommandResultCodec.encode(report)

        assertFalse(encoded.contains("threadDump"), encoded)
        assertEquals(DecodeResult.Decoded(report), CommandResultCodec.decode(encoded))
    }

    @Test
    fun `writes the skiko version as skikoVersion`() {
        val encoded = CommandResultCodec.encode(sampleProcessReport())

        assertTrue(encoded.contains(""""compose":{"version":"1.12.2","skikoVersion":"0.150.2"}"""), encoded)
    }

    @Test
    fun `reads an unknown thread state as unknown`() {
        val thread = """{"id":1,"name":"main","state":"parked","isDaemon":false,"frames":[],"isStackCut":false}"""

        val text = reportText().removeSuffix("}") + ""","threadDump":[$thread]}"""

        val decoded = CommandResultCodec.decode(text)

        val report = (decoded as DecodeResult.Decoded).value as CommandResult.ProcessReport
        assertEquals(ThreadState.UNKNOWN, report.threadDump?.single()?.state)
    }

    @Test
    fun `rejects a negative byte count`() {
        val memory = """{"heap":{"usedBytes":-1,"committedBytes":2},"nonHeap":{"usedBytes":3,"committedBytes":4}}"""

        assertTrue(rejectionOf(reportText(memory = memory)).contains("memory.heap.usedBytes"))
    }

    @Test
    fun `rejects a report with no processor`() {
        val runtime = """{"processors":0,"startTimeMs":1764684151000,"uptimeMs":192000}"""

        assertTrue(rejectionOf(reportText(runtime = runtime)).contains("runtime.processors"))
    }

    @Test
    fun `rejects a sample of no length`() {
        assertTrue(rejectionOf(reportText(cpu = """{"sampleWallNs":0}""")).contains("cpu.sampleWallNs"))
    }
}
