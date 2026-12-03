package com.mitsinsar.cdb.agent.process

import java.lang.management.ManagementFactory

const val FAKE_PROCESSORS = 3
const val FAKE_CPU_NS = 2_000_000L

internal fun testProcessReader(property: (String) -> String? = { name -> "value of $name" }): ProcessReader =
    ProcessReader(
        cpu = CpuSampler(cpuTimeNs = { FAKE_CPU_NS }, nanoTime = { 0L }, sleep = {}),
        compose = ComposeVersionReader { emptyList() },
        sources =
            ProcessSources(
                runtime = ManagementFactory.getRuntimeMXBean(),
                memory = ManagementFactory.getMemoryMXBean(),
                threads = ManagementFactory.getThreadMXBean(),
                property = property,
                processors = { FAKE_PROCESSORS },
            ),
    )
