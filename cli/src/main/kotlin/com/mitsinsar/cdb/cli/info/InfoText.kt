package com.mitsinsar.cdb.cli.info

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.text.countText
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.process.ComposeVersions
import com.mitsinsar.cdb.protocol.process.RuntimeFacts
import com.mitsinsar.cdb.protocol.process.ThreadCounts

internal object InfoText {
    const val HELP = "Show the app's process: memory, threads, CPU, Java and uptime."
    const val EXAMPLE = "Example: cdb info -a MyApp --threads"
    const val THREADS_FLAG = "--threads"
    const val THREADS_HELP = "Add a thread dump: each thread's state, lock and top 32 stack frames."

    const val APP_LABEL = "App"
    const val UPTIME_LABEL = "Uptime"
    const val JAVA_LABEL = "Java"
    const val SYSTEM_LABEL = "System"
    const val COMPOSE_LABEL = "Compose"
    const val HEAP_LABEL = "Heap"
    const val NON_HEAP_LABEL = "Non-heap"
    const val THREADS_LABEL = "Threads"
    const val CPU_LABEL = "CPU"

    const val UNKNOWN = "unknown"
    const val NO_MAX = "no max"

    const val EVENT_THREAD_MARK = "event thread"
    const val DAEMON_MARK = "daemon"
    const val ON_LOCK = "on"
    const val OWNED_BY = "owned by"
    const val FRAME_PREFIX = "    at "
    const val STACK_CUT = "    (more frames not shown)"

    fun appLine(app: PortFile): String = "${CliText.appLabel(app.name, app.pid)}, agent ${app.agentVersion}"

    fun uptimeLine(
        uptime: String,
        startedAt: String,
    ): String = "$uptime, since $startedAt"

    fun javaLine(runtime: RuntimeFacts): String =
        "${known(runtime.javaVersion)} (${known(runtime.javaVendor)}), " +
            "${known(runtime.vmName)} ${known(runtime.vmVersion)}"

    fun systemLine(runtime: RuntimeFacts): String =
        "${known(runtime.osName)} ${known(runtime.osVersion)} ${known(runtime.osArch)}, " +
            countText(runtime.processors, "processor", "processors")

    fun composeLine(versions: ComposeVersions): String = "${known(versions.compose)}, Skiko ${known(versions.skiko)}"

    fun memoryLine(
        used: String,
        committed: String,
        max: String,
    ): String = "$used used, $committed committed, $max"

    fun maxText(max: String): String = "$max max"

    fun threadsLine(counts: ThreadCounts): String = "${counts.live} live, ${counts.daemon} daemon, ${counts.peak} peak"

    fun cpuLine(
        recentShare: String,
        sampleLength: String,
        total: String,
    ): String = "$recentShare of one processor over the last $sampleLength, $total in total"

    fun known(value: String?): String = value ?: UNKNOWN
}
