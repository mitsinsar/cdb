package com.mitsinsar.cdb.protocol.process

import com.mitsinsar.cdb.protocol.response.CommandResult

fun sampleRuntimeFacts(): RuntimeFacts =
    RuntimeFacts(
        javaVersion = "21.0.11",
        javaVendor = "JetBrains s.r.o.",
        vmName = "OpenJDK 64-Bit Server VM",
        vmVersion = "21.0.11+1-b1059.1",
        vmVendor = "JetBrains s.r.o.",
        osName = "Mac OS X",
        osVersion = "15.6",
        osArch = "aarch64",
        processors = 10,
        startTimeMs = 1_764_684_151_000L,
        uptimeMs = 192_000L,
    )

fun sampleMemoryFacts(): MemoryFacts =
    MemoryFacts(
        heap = MemoryUse(usedBytes = 222_716_723L, committedBytes = 268_435_456L, maxBytes = 4_294_967_296L),
        nonHeap = MemoryUse(usedBytes = 102_865_100L, committedBytes = 109_051_904L, maxBytes = null),
    )

fun sampleEventThread(): ThreadSnapshot =
    ThreadSnapshot(
        id = 23L,
        name = "AWT-EventQueue-0",
        state = ThreadState.WAITING,
        isDaemon = false,
        lock = "java.util.concurrent.CountDownLatch\$Sync@5e2de80c",
        lockOwner = "main",
        frames = listOf("java.base@21.0.11/jdk.internal.misc.Unsafe.park(Native Method)"),
        isStackCut = true,
    )

fun sampleProcessReport(): CommandResult.ProcessReport =
    CommandResult.ProcessReport(
        runtime = sampleRuntimeFacts(),
        memory = sampleMemoryFacts(),
        threads = ThreadCounts(live = 41, daemon = 28, peak = 45),
        cpu = CpuSample(totalMs = 18_200L, sampleCpuNs = 15_500_000L, sampleWallNs = 500_210_000L),
        compose = ComposeVersions(compose = "1.12.2", skiko = "0.150.2"),
        threadDump = listOf(sampleEventThread()),
    )

fun sampleReportWithEveryOptionalFieldAbsent(): CommandResult.ProcessReport =
    CommandResult.ProcessReport(
        runtime =
            sampleRuntimeFacts().copy(
                javaVersion = null,
                javaVendor = null,
                vmName = null,
                vmVersion = null,
                vmVendor = null,
                osName = null,
                osVersion = null,
                osArch = null,
            ),
        memory =
            MemoryFacts(
                heap = MemoryUse(usedBytes = 1L, committedBytes = 2L, maxBytes = null),
                nonHeap = MemoryUse(usedBytes = 3L, committedBytes = 4L, maxBytes = null),
            ),
        threads = ThreadCounts(live = 1, daemon = 0, peak = 1),
        cpu = CpuSample(totalMs = null, sampleCpuNs = null, sampleWallNs = 1L),
        compose = ComposeVersions(compose = null, skiko = null),
        threadDump = listOf(sampleEventThread().copy(lock = null, lockOwner = null)),
    )
