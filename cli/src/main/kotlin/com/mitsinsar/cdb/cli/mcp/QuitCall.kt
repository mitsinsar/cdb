package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.quit.AppQuitter
import com.mitsinsar.cdb.cli.quit.DEFAULT_QUIT_TIMEOUT_MS
import com.mitsinsar.cdb.cli.quit.ForcedQuitPrinter
import com.mitsinsar.cdb.cli.quit.QuitOutcome
import com.mitsinsar.cdb.cli.quit.QuitPrinter
import com.mitsinsar.cdb.mcp.tools.cdb.QuitRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer

internal class QuitCall(
    private val quitter: AppQuitter,
) {
    fun quit(request: QuitRequest): ToolAnswer = answerOf(outcomeOf(request))

    private fun outcomeOf(request: QuitRequest): QuitOutcome {
        val timeoutMs = request.timeoutMs ?: DEFAULT_QUIT_TIMEOUT_MS
        if (request.force) return quitter.quitForced(request.app, timeoutMs)
        return quitter.quit(request.app, timeoutMs)
    }

    private fun answerOf(outcome: QuitOutcome): ToolAnswer =
        when (outcome) {
            is QuitOutcome.Quit -> {
                succeeded(QuitPrinter.text(outcome), QuitPrinter.json(outcome))
            }

            is QuitOutcome.Forced -> {
                succeeded(ForcedQuitPrinter.text(outcome), ForcedQuitPrinter.json(outcome))
            }

            is QuitOutcome.ForcedAtTimeout -> {
                succeeded(
                    ForcedQuitPrinter.timeoutText(outcome),
                    ForcedQuitPrinter.timeoutJson(outcome),
                )
            }

            is QuitOutcome.NoWindow -> {
                failedWith(QuitPrinter.noWindow(outcome, MCP_QUIT_NAMES))
            }

            is QuitOutcome.StillRunning -> {
                failedWith(QuitPrinter.stillRunning(outcome, MCP_QUIT_NAMES))
            }

            is QuitOutcome.KeptRunning -> {
                failedWith(QuitPrinter.keptRunning(outcome, MCP_QUIT_NAMES))
            }

            is QuitOutcome.Failed -> {
                failedWith(outcome.failure)
            }
        }
}
