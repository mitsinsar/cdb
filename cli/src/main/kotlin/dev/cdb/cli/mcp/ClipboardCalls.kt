package dev.cdb.cli.mcp

import dev.cdb.cli.ClipboardText
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.clipboard.characterCountOf
import dev.cdb.cli.typedOutcomeOf
import dev.cdb.mcp.tools.cdb.ClipboardGetRequest
import dev.cdb.mcp.tools.cdb.ClipboardSetRequest
import dev.cdb.mcp.tools.cdb.ToolAnswer
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.CommandResultCodec

internal fun readClipboard(
    request: ClipboardGetRequest,
    runner: CommandRunner,
): ToolAnswer =
    typedOutcomeOf<CommandResult.ClipboardText>(runner.runIfSupported(request.app, Command.ClipboardGet))
        .toAnswer { answer -> succeeded(answer.result.text.orEmpty(), CommandResultCodec.encodeObject(answer.result)) }

internal fun writeClipboard(
    request: ClipboardSetRequest,
    runner: CommandRunner,
): ToolAnswer =
    typedOutcomeOf<CommandResult.ClipboardWritten>(
        runner.runIfSupported(request.app, Command.ClipboardSet(request.text)),
    ).toAnswer { answer ->
        succeeded(ClipboardText.set(characterCountOf(request.text)), CommandResultCodec.encodeObject(answer.result))
    }
