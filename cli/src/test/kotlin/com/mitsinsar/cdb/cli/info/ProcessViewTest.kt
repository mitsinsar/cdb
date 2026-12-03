package com.mitsinsar.cdb.cli.info

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ProcessViewTest {
    @Test
    fun `works out the cpu share of one processor`() {
        val cpu = SAMPLE_REPORT.cpu.copy(sampleCpuNs = 1_250_000_000L, sampleWallNs = 500_000_000L)
        val report = SAMPLE_REPORT.copy(cpu = cpu)

        val view = processViewOf(PROCESS_APP, report)

        assertEquals(250.0, view.recentPercent)
    }

    @Test
    fun `rounds the share to one decimal`() {
        val view = processViewOf(PROCESS_APP, SAMPLE_REPORT)

        assertEquals(3.1, view.recentPercent)
    }

    @Test
    fun `has no share when the sample has no cpu time`() {
        val report = SAMPLE_REPORT.copy(cpu = SAMPLE_REPORT.cpu.copy(sampleCpuNs = null))

        val view = processViewOf(PROCESS_APP, report)

        assertNull(view.recentPercent)
    }

    @Test
    fun `rounds the sample length to whole milliseconds`() {
        val view = processViewOf(PROCESS_APP, SAMPLE_REPORT)

        assertEquals(500L, view.sampleMs)
    }

    @Test
    fun `writes the start as a utc instant`() {
        val report = SAMPLE_REPORT.copy(runtime = SAMPLE_RUNTIME.copy(startTimeMs = 1_796_220_151_789L))

        val view = processViewOf(PROCESS_APP, report)

        assertEquals("2026-12-02T14:02:31Z", view.startedAt)
    }

    @Test
    fun `puts event threads first and marks them`() {
        val report = SAMPLE_REPORT.copy(threadDump = listOf(WORKER_THREAD, EVENT_THREAD, DAEMON_THREAD))

        val view = processViewOf(PROCESS_APP, report)

        assertEquals(
            listOf(ThreadLine(EVENT_THREAD, true), ThreadLine(WORKER_THREAD, false), ThreadLine(DAEMON_THREAD, false)),
            view.threads,
        )
    }

    @Test
    fun `has no thread lines without a dump`() {
        val view = processViewOf(PROCESS_APP, SAMPLE_REPORT)

        assertNull(view.threads)
    }
}
