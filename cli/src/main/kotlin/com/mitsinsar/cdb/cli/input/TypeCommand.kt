package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.validate
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.ClearText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.gesture.targetWaitOption
import com.mitsinsar.cdb.cli.gesture.targetWaitOrUsageError
import com.mitsinsar.cdb.cli.wait.WaitEnvironment
import com.mitsinsar.cdb.cli.wait.targetWaitProgress
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

internal class TypeCommand(
    private val runner: CommandRunner,
    environment: WaitEnvironment,
) : AppCommand(name = "type") {
    init {
        keepTextOutOfErrors(InputText.EXTRA_ARGUMENT, InputText.UNKNOWN_OPTION)
    }

    private val text by argument(help = InputText.TYPE_TEXT_HELP).validate { value ->
        if (value.isEmpty() && !isClear) fail(ClearText.EMPTY_TEXT_WITHOUT_CLEAR)
    }
    private val targetOptions by InputTargetOptions(INTO_FLAGS)
    private val isClear by option("--clear", help = InputText.CLEAR_OPTION_HELP).flag()
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = InputText.TYPE_HELP

    override fun helpEpilog(context: Context): String = InputText.TYPE_EXAMPLE

    override fun run() {
        val target = draftOrUsageError(targetOptions.choice())
        val waitMs = targetWaitOrUsageError(requestedWaitMs, target, INTO_FLAGS.targetNames)
        val type = draftWithOptional(target) { resolved -> Command.Type(text, resolved, window, isClear, waitMs) }
        val outcome = progress.showWhile(listOfNotNull(target), waitMs) { runner.runIfSupported(options.app, type) }
        val answer = answerOrExit<CommandResult.Typed>(outcome)
        echo(render(answer.result))
    }

    private fun render(result: CommandResult.Typed): String {
        if (options.json) return CommandResultCodec.encode(result)
        return typeResultText(text, result)
    }
}
