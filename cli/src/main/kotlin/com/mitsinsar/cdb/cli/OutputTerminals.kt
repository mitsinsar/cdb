package com.mitsinsar.cdb.cli

internal data class OutputTerminals(
    val isStdoutTerminal: Boolean,
    val isStderrTerminal: Boolean,
)

internal fun consoleTerminals(): OutputTerminals {
    val isTerminal = isConsoleTerminal()
    return OutputTerminals(isStdoutTerminal = isTerminal, isStderrTerminal = isTerminal)
}

// A step's output is passed on or captured into run's JSON report, so it must not depend on where cdb runs:
// stdout always ends its line, and stderr carries no terminal-only notes or redrawn progress line.
internal val STEP_TERMINALS = OutputTerminals(isStdoutTerminal = true, isStderrTerminal = false)
