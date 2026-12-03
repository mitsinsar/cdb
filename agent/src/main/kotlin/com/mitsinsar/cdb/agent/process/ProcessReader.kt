package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.response.CommandResult
import java.lang.management.ManagementFactory
import java.lang.management.MemoryMXBean
import java.lang.management.RuntimeMXBean
import java.lang.management.ThreadMXBean

internal data class ProcessSources(
    val runtime: RuntimeMXBean,
    val memory: MemoryMXBean,
    val threads: ThreadMXBean,
    val property: (String) -> String?,
    val processors: () -> Int,
)

internal class ProcessReader(
    private val cpu: CpuSampler,
    private val compose: ComposeVersionReader,
    private val sources: ProcessSources,
) {
    fun read(withThreads: Boolean): CommandResult.ProcessReport {
        val sample = cpu.sample()
        val report =
            CommandResult.ProcessReport(
                runtime = readRuntimeFacts(sources.runtime, sources.property, sources.processors()),
                memory = readMemoryFacts(sources.memory),
                threads = readThreadCounts(sources.threads),
                cpu = sample,
                compose = compose.read(),
            )
        if (!withThreads) return report
        return report.copy(threadDump = readThreadDump(sources.threads))
    }
}

internal fun systemProcessReader(): ProcessReader =
    ProcessReader(
        cpu = CpuSampler(::processCpuTimeNs, System::nanoTime) { milliseconds -> Thread.sleep(milliseconds) },
        compose = ComposeVersionReader(::systemClassLoaders),
        sources =
            ProcessSources(
                runtime = ManagementFactory.getRuntimeMXBean(),
                memory = ManagementFactory.getMemoryMXBean(),
                threads = ManagementFactory.getThreadMXBean(),
                property = System::getProperty,
                processors = Runtime.getRuntime()::availableProcessors,
            ),
    )
