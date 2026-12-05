package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.quit.AppQuitter
import com.mitsinsar.cdb.cli.quit.DEFAULT_QUIT_TIMEOUT_MS
import com.mitsinsar.cdb.cli.quit.QuitOutcome
import com.mitsinsar.cdb.cli.quit.QuitPrinter
import com.mitsinsar.cdb.mcp.tools.cdb.QuitRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class QuitCall(
    private val quitter: AppQuitter,
) {
    fun quit(request: QuitRequest): ToolAnswer =
        when (val outcome = quitter.quit(request.app, request.timeoutMs ?: DEFAULT_QUIT_TIMEOUT_MS)) {
            is QuitOutcome.Quit -> succeeded(QuitPrinter.text(outcome), QuitPrinter.json(outcome))
            is QuitOutcome.NoWindow -> failedWith(QuitPrinter.noWindow(outcome))
            is QuitOutcome.StillRunning -> failedWith(QuitPrinter.stillRunning(outcome))
            is QuitOutcome.KeptRunning -> failedWith(QuitPrinter.keptRunning(outcome))
            is QuitOutcome.Failed -> failedWith(outcome.failure)
        }
}
