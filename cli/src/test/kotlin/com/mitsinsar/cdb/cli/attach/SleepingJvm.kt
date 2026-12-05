package com.mitsinsar.cdb.cli.attach

internal const val SLEEPING_JVM_READY_LINE = "ready"

fun main() {
    println(SLEEPING_JVM_READY_LINE)
    System.out.flush()
    Thread.sleep(Long.MAX_VALUE)
}
