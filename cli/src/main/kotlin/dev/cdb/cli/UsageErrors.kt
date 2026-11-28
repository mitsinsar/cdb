package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.PrintHelpMessage
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.parse

fun CliktCommand.parseWithExitCodes(arguments: List<String>) {
    try {
        parse(arguments)
    } catch (error: CliktError) {
        if (!isUsageError(error)) throw error
        echoFormattedHelp(error)
        throw ProgramResult(ExitCode.BAD_USAGE.value)
    }
}

private fun isUsageError(error: CliktError): Boolean = error is UsageError || (error is PrintHelpMessage && error.error)
