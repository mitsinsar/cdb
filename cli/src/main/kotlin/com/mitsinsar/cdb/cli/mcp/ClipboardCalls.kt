package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.ClipboardText
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.clipboard.characterCountOf
import com.mitsinsar.cdb.cli.typedOutcomeOf
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardGetRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ClipboardSetRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.CommandResultCodec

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
