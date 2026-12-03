package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.client.samplePortFile
import com.mitsinsar.cdb.protocol.process.ComposeVersions
import com.mitsinsar.cdb.protocol.process.CpuSample
import com.mitsinsar.cdb.protocol.process.MemoryFacts
import com.mitsinsar.cdb.protocol.process.MemoryUse
import com.mitsinsar.cdb.protocol.process.RuntimeFacts
import com.mitsinsar.cdb.protocol.process.ThreadCounts
import com.mitsinsar.cdb.protocol.process.ThreadSnapshot
import com.mitsinsar.cdb.protocol.process.ThreadState
import com.mitsinsar.cdb.protocol.response.CommandResult

internal val PROCESS_APP = samplePortFile(pid = 4812, name = "MyApp")

internal val SAMPLE_RUNTIME =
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
        startTimeMs = 1_796_220_151_000L,
        uptimeMs = 192_000L,
    )

internal val SAMPLE_REPORT =
    CommandResult.ProcessReport(
        runtime = SAMPLE_RUNTIME,
        memory =
            MemoryFacts(
                heap = MemoryUse(usedBytes = 222_716_723L, committedBytes = 268_435_456L, maxBytes = 4_294_967_296L),
                nonHeap = MemoryUse(usedBytes = 102_865_100L, committedBytes = 109_051_904L, maxBytes = null),
            ),
        threads = ThreadCounts(live = 41, daemon = 28, peak = 45),
        cpu = CpuSample(totalMs = 18_200L, sampleCpuNs = 15_500_000L, sampleWallNs = 500_210_000L),
        compose = ComposeVersions(compose = "1.12.2", skiko = "0.150.2"),
    )

internal val EVENT_THREAD =
    ThreadSnapshot(
        id = 23,
        name = "AWT-EventQueue-0",
        state = ThreadState.WAITING,
        isDaemon = false,
        lock = "java.util.concurrent.CountDownLatch\$Sync@5e2de80c",
        lockOwner = null,
        frames = listOf("java.base@21.0.11/jdk.internal.misc.Unsafe.park(Native Method)"),
        isStackCut = true,
    )

internal val WORKER_THREAD =
    ThreadSnapshot(
        id = 31,
        name = "worker-1",
        state = ThreadState.BLOCKED,
        isDaemon = false,
        lock = "java.lang.Object@1a2b3c",
        lockOwner = "main",
        frames = listOf("com.example.Store.save(Store.kt:42)"),
        isStackCut = false,
    )

internal val DAEMON_THREAD =
    ThreadSnapshot(
        id = 40,
        name = "cdb-agent-worker",
        state = ThreadState.RUNNABLE,
        isDaemon = true,
        lock = null,
        lockOwner = null,
        frames = listOf("java.management@21.0.11/sun.management.ThreadImpl.dumpThreads0(Native Method)"),
        isStackCut = false,
    )
