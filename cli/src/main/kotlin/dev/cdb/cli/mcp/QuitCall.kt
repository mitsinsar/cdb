package dev.cdb.cli.mcp

import dev.cdb.cli.quit.AppQuitter
import dev.cdb.cli.quit.DEFAULT_QUIT_TIMEOUT_MS
import dev.cdb.cli.quit.QuitOutcome
import dev.cdb.cli.quit.QuitPrinter
import dev.cdb.mcp.tools.cdb.QuitRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer

internal class QuitCall(
    private val quitter: AppQuitter,
) {
    fun quit(request: QuitRequest): ToolAnswer =
        when (val outcome = quitter.quit(request.app, request.timeoutMs ?: DEFAULT_QUIT_TIMEOUT_MS)) {
            is QuitOutcome.Quit -> succeeded(QuitPrinter.text(outcome), QuitPrinter.json(outcome))
            is QuitOutcome.NoWindow -> failedWith(QuitPrinter.noWindow(outcome))
            is QuitOutcome.StillRunning -> failedWith(QuitPrinter.stillRunning(outcome))
            is QuitOutcome.Failed -> failedWith(outcome.failure)
        }
}
