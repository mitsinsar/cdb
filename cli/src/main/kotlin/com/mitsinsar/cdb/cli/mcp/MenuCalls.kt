package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.cli.menu.MenuPrinter
import com.mitsinsar.cdb.cli.menu.MenuText
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.MenuRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult

internal fun listMenus(
    request: MenuRequest,
    runner: CommandRunner,
): ToolAnswer {
    val command = Command.ListMenu(windowOf(request.window))
    return typedOutcomeOf<CommandResult.MenuList>(runner.runIfSupported(request.app, command)).toAnswer { answer ->
        succeeded(MenuPrinter.text(answer.result.menus), MenuPrinter.listJson(answer.app, answer.result))
    }
}

internal fun chooseMenuItem(
    request: MenuRequest,
    runner: CommandRunner,
): ToolAnswer {
    val command = Command.InvokeMenu(windowOf(request.window), request.path)
    return typedOutcomeOf<CommandResult.MenuInvoked>(runner.runIfSupported(request.app, command)).toAnswer { answer ->
        succeeded(
            MenuText.chose(answer.result.path, labelOf(answer.app)),
            MenuPrinter.invokedJson(answer.app, answer.result),
        )
    }
}
