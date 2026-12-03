package com.mitsinsar.cdb.agent.logs

import java.io.PrintStream

internal interface StreamSlot {
    fun get(): PrintStream

    fun set(stream: PrintStream)
}

internal object SystemOutSlot : StreamSlot {
    override fun get(): PrintStream = System.out

    override fun set(stream: PrintStream) = System.setOut(stream)
}

internal object SystemErrSlot : StreamSlot {
    override fun get(): PrintStream = System.err

    override fun set(stream: PrintStream) = System.setErr(stream)
}
