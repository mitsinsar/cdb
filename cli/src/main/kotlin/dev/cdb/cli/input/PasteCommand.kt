package dev.cdb.cli.input

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.validate
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import dev.cdb.cli.AppCommand
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.PasteText
import dev.cdb.cli.draftWithOptional
import dev.cdb.cli.window.windowOption
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal class PasteCommand(
    private val runner: CommandRunner,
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

    override fun help(context: Context): String = PasteText.HELP

    override fun helpEpilog(context: Context): String = PasteText.EXAMPLE

    override fun run() {
        val target = draftOrUsageError(targetOptions.choice())
        val paste =
            draftWithOptional(target) { resolved -> Command.Paste(text, resolved, window, restore = !isNoRestore) }
        val answer = answerOrExit<CommandResult.Pasted>(runner.runIfSupported(options.app, paste))
        echo(if (options.json) CommandResultCodec.encode(answer.result) else pastedText(answer.result))
    }
}
