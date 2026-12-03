package com.mitsinsar.cdb.cli

import java.io.Console

// Console.isTerminal() is public API from JDK 22, where System.console() is non-null even when output is
// redirected. The CLI targets Java 17, so it is looked up by name; before 22 a non-null console already means
// stdin and stdout are a terminal. No public JDK API asks about stderr itself.
private const val IS_TERMINAL_METHOD = "isTerminal"

internal enum class ConsoleKind { NONE, UNCHECKED, TERMINAL, REDIRECTED }

internal fun isTerminal(kind: ConsoleKind): Boolean = kind == ConsoleKind.TERMINAL || kind == ConsoleKind.UNCHECKED

internal fun isConsoleTerminal(): Boolean = isTerminal(currentConsoleKind())

internal fun currentConsoleKind(): ConsoleKind {
    val console = System.console() ?: return ConsoleKind.NONE
    val isTerminal =
        try {
            Console::class.java.getMethod(IS_TERMINAL_METHOD).invoke(console)
        } catch (_: NoSuchMethodException) {
            return ConsoleKind.UNCHECKED
        }
    if (isTerminal == true) return ConsoleKind.TERMINAL
    return ConsoleKind.REDIRECTED
}
