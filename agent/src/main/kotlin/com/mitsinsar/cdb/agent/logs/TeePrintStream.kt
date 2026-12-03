package com.mitsinsar.cdb.agent.logs

import java.io.OutputStream
import java.io.PrintStream
import java.nio.charset.Charset

internal class TeePrintStream(
    forwarder: OutputStream,
    charset: Charset,
    private val original: PrintStream,
) : PrintStream(forwarder, true, charset) {
    // The original PrintStream keeps its own write failures to itself, so the host can only see them through it.
    override fun checkError(): Boolean = super.checkError() || original.checkError()
}
