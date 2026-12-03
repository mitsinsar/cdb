package com.mitsinsar.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.MultiUsageError
import com.github.ajalt.clikt.core.PrintHelpMessage
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.parse

fun CliktCommand.parseWithExitCodes(arguments: List<String>) {
    try {
        parse(arguments)
    } catch (error: CliktError) {
        if (!isUsageError(error)) throw error
        adoptCommandContext(error)
        echoFormattedHelp(error)
        throw ProgramResult(ExitCode.BAD_USAGE.value)
    }
}

internal fun isUsageError(error: CliktError): Boolean =
    error is UsageError || (error is PrintHelpMessage && error.error)

// Clikt builds a MultiUsageError without a context, so it would be formatted with the root command's usage line and
// localization instead of those of the command the errors belong to.
internal fun adoptCommandContext(error: CliktError) {
    if (error !is MultiUsageError || error.context != null) return
    error.context = error.errors.firstNotNullOfOrNull { inner -> inner.context }
}
