package com.mitsinsar.cdb.cli

private const val EXIT_CODES_HEADING = "Exit codes:"
internal const val HELP_LINE_BREAK = "\u0085"

internal object ExitCodeText {
    fun help(): String = (listOf(EXIT_CODES_HEADING) + ExitCode.entries.map(::line)).joinToString(HELP_LINE_BREAK)

    fun line(code: ExitCode): String = "${code.value} ${meaningOf(code)}"

    fun meaningOf(code: ExitCode): String =
        when (code) {
            ExitCode.DONE -> "done"
            ExitCode.CHECK_FAILED -> "the check failed: no match, several matches, or a timeout"
            ExitCode.BAD_USAGE -> "bad usage, or the app rejected the request"
            ExitCode.NO_APP -> "no app found, or the app could not be reached"
            ExitCode.AGENT_ERROR -> "the cdb agent in the app, or cdb inside run or shell, hit an internal error"
        }
}
