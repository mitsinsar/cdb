package dev.cdb.cli.wait

internal interface ProgressHost {
    fun nowMs(): Long

    fun everySecond(action: () -> Unit): AutoCloseable
}
