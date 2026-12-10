package com.mitsinsar.cdb.integration

import java.nio.file.Path
import java.util.concurrent.TimeUnit

private const val JCMD_TIMEOUT_SECONDS = 30L
private const val EVENT_THREAD_NAME_START = "\"AWT-EventQueue"

fun eventThreadStackOf(pid: Long): String {
    val jcmd = Path.of(System.getProperty("java.home"), "bin", "jcmd").toString()
    val process = ProcessBuilder(jcmd, pid.toString(), "Thread.print").redirectErrorStream(true).start()
    val dump = process.inputStream.bufferedReader().readText()
    if (!process.waitFor(JCMD_TIMEOUT_SECONDS, TimeUnit.SECONDS)) return "jcmd gave no thread dump in time"
    return eventThreadBlockOf(dump) ?: "No event dispatch thread in the dump:\n$dump"
}

private fun eventThreadBlockOf(dump: String): String? {
    val start = dump.indexOf(EVENT_THREAD_NAME_START)
    if (start < 0) return null
    val end = dump.indexOf("\n\n", start).takeIf { index -> index >= 0 } ?: dump.length
    return dump.substring(start, end)
}
