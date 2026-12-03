package com.mitsinsar.cdb.cli.open

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.OpenTarget
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class OpenCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "open") {
    private val words by argument(name = "target", help = OpenText.TARGET_HELP).multiple()

    override fun help(context: Context): String = OpenText.HELP

    override fun helpEpilog(context: Context): String = OpenText.EXAMPLE

    override fun run() {
        when (val parse = parseOpenArguments(words)) {
            OpenParse.ListAll -> listTargets()
            is OpenParse.Route -> open(parse.target)
            is OpenParse.Link -> open(parse.target)
            is OpenParse.Invalid -> throw UsageError(parse.message).apply { context = currentContext }
        }
    }

    private fun listTargets() {
        val answer = answerOrExit<CommandResult.Routes>(runner.runIfSupported(options.app, Command.ListRoutes))
        printRoutes(answer.result)
        OpenPrinter.nothingRegisteredNote(answer.result, labelOf(answer.app))?.let { note -> echo(note, err = true) }
    }

    private fun printRoutes(routes: CommandResult.Routes) {
        if (options.json) {
            echo(OpenPrinter.routesJson(routes).toJsonText())
            return
        }
        OpenPrinter.routeLines(routes).forEach(::echo)
    }

    private fun open(target: OpenTarget) {
        val answer = answerOrExit<CommandResult.Opened>(runner.runIfSupported(options.app, Command.Open(target)))
        if (options.json) {
            echo(OpenPrinter.openedJson(target).toJsonText())
            return
        }
        echo(OpenPrinter.openedText(target, labelOf(answer.app)))
    }
}
