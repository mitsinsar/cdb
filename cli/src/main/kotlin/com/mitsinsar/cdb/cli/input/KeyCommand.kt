package com.mitsinsar.cdb.cli.input

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.convert
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.InputText
import com.mitsinsar.cdb.cli.draftWithOptional
import com.mitsinsar.cdb.cli.gesture.targetWaitOption
import com.mitsinsar.cdb.cli.gesture.targetWaitOrUsageError
import com.mitsinsar.cdb.cli.wait.WaitEnvironment
import com.mitsinsar.cdb.cli.wait.targetWaitProgress
import com.mitsinsar.cdb.cli.window.windowOption
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.KeyPress
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

private data class RequestedKey(
    val spec: String,
    val keyPress: KeyPress,
)

internal class KeyCommand(
    private val runner: CommandRunner,
    environment: WaitEnvironment,
) : AppCommand(name = "key") {
    private val keys by argument(name = "keys", help = InputText.KEYS_HELP)
        .convert { spec ->
            when (val parse = parseKeySpec(spec)) {
                is KeySpecParse.Parsed -> RequestedKey(spec, parse.keyPress)
                is KeySpecParse.Invalid -> fail(parse.reason)
            }
        }.multiple(required = true)
    private val targetOptions by InputTargetOptions(ON_FLAGS)
    private val window by windowOption()
    private val requestedWaitMs by targetWaitOption()
    private val progress = targetWaitProgress(environment)

    override fun help(context: Context): String = InputText.KEY_HELP

    override fun helpEpilog(context: Context): String = InputText.KEY_EXAMPLE

    override fun run() {
        val target = draftOrUsageError(targetOptions.choice())
        val presses = keys.map(RequestedKey::keyPress)
        val waitMs = targetWaitOrUsageError(requestedWaitMs, target, ON_FLAGS.targetNames)
        val key = draftWithOptional(target) { resolved -> Command.Key(presses, resolved, window, waitMs) }
        val outcome = progress.showWhile(listOfNotNull(target), waitMs) { runner.runIfSupported(options.app, key) }
        val answer = answerOrExit<CommandResult.Pressed>(outcome)
        echo(render(answer.result))
    }

    private fun render(result: CommandResult.Pressed): String {
        if (options.json) return CommandResultCodec.encode(result)
        return pressedText(result, keys.map(RequestedKey::spec))
    }
}
