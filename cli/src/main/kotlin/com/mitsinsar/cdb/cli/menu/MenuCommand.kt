package com.mitsinsar.cdb.cli.menu

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.mitsinsar.cdb.cli.AppAnswer
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.json.toJsonText
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal class MenuCommand(
    private val runner: CommandRunner,
) : AppCommand(name = "menu") {
    private val window by windowOption(MenuText.WINDOW_OPTION_HELP)
    private val path by argument(name = "name", help = MenuText.PATH_HELP).multiple()

    override fun help(context: Context): String = MenuText.HELP

    override fun helpEpilog(context: Context): String = MenuText.EXAMPLE

    override fun run() {
        if (path.isEmpty()) list() else choose()
    }

    private fun list() {
        val outcome = runner.runIfSupported(options.app, Command.ListMenu(window))
        val answer = answerOrExit<CommandResult.MenuList>(outcome)
        echo(if (options.json) MenuPrinter.listJson(answer.app, answer.result).toJsonText() else listText(answer))
    }

    private fun choose() {
        val outcome = runner.runIfSupported(options.app, Command.InvokeMenu(window, path))
        val answer = answerOrExit<CommandResult.MenuInvoked>(outcome)
        echo(if (options.json) MenuPrinter.invokedJson(answer.app, answer.result).toJsonText() else choseText(answer))
    }

    private fun listText(answer: AppAnswer<CommandResult.MenuList>): String = MenuPrinter.text(answer.result.menus)

    private fun choseText(answer: AppAnswer<CommandResult.MenuInvoked>): String =
        MenuText.chose(answer.result.path, labelOf(answer.app))
}
