package com.mitsinsar.cdb.agent.logs

import java.io.PrintWriter
import java.io.StringWriter

internal const val STACK_TRACE_MAX_CHARS = 65_536

internal fun stackTraceText(error: Throwable): String {
    val text = StringWriter()
    error.printStackTrace(PrintWriter(text))
    return text.toString().take(STACK_TRACE_MAX_CHARS)
}
