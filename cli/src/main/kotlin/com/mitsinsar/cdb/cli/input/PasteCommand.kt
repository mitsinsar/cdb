package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.validate
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.PasteText
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.gesture.targetWaitOption
import com.mitsinsar.cdb.cli.gesture.targetWaitOrUsageError
import com.mitsinsar.cdb.cli.wait.WaitEnvironment
import com.mitsinsar.cdb.cli.wait.targetWaitProgress
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal class PasteCommand(
    private val runner: CommandRunner,
    environment: WaitEnvironment,
) : AppCommand(name = "paste") {
    init {
        keepTextOutOfErrors(PasteText.EXTRA_ARGUMENT, PasteText.UNKNOWN_OPTION)
    }

    private val text by argument(help = PasteText.TEXT_HELP).validate { value ->
        if (value.isEmpty()) fail(PasteText.EMPTY_TEXT)
    }
    private val targetOptions by InputTargetOptions(PASTE_FLAGS)
    private val isNoRestore by option("--no-restore", help = PasteText.NO_RESTORE_OPTION_HELP).flag()
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = PasteText.HELP

    override fun helpEpilog(context: Context): String = PasteText.EXAMPLE

    override fun run() {
        val target = draftOrUsageError(targetOptions.choice())
        val waitMs = targetWaitOrUsageError(requestedWaitMs, target, PASTE_FLAGS.targetNames)
        val paste =
            draftWithOptional(target) { resolved -> Command.Paste(text, resolved, window, !isNoRestore, waitMs) }
        val outcome = progress.showWhile(listOfNotNull(target), waitMs) { runner.runIfSupported(options.app, paste) }
        val answer = answerOrExit<CommandResult.Pasted>(outcome)
        echo(if (options.json) CommandResultCodec.encode(answer.result) else pastedText(answer.result))
    }
}
