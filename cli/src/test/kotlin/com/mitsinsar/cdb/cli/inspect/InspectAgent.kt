package com.mitsinsar.cdb.cli.inspect

import com.mitsinsar.cdb.cli.CLI_FLAG_NAMES
import com.mitsinsar.cdb.cli.CommandRunner
import com.mitsinsar.cdb.cli.RunnerSetup
import com.mitsinsar.cdb.cli.marks.MemoryMarkStore
import com.mitsinsar.cdb.client.allAliveAppDirectory
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import com.mitsinsar.cdb.protocol.request.SLICE_ONE_COMMANDS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.Response
import java.nio.file.Path

internal val inspectableInfo =
    CommandResult.InfoResult("0.1.0", 1, SLICE_ONE_COMMANDS, features = listOf(FEATURE_SCREENSHOT_TREE))

internal val oldInfo = CommandResult.InfoResult("0.0.9", 1, SLICE_ONE_COMMANDS)

internal val noWindowRefusal = AgentError.NotFound(emptyList(), MissingSubject.WINDOW)

internal fun runnerAnswering(
    home: Path,
    send: (Command) -> ClientResult,
): CommandRunner =
    CommandRunner(RunnerSetup(allAliveAppDirectory(home), CLI_FLAG_NAMES, MemoryMarkStore())) { _, command, _ ->
        send(command)
    }

internal fun answered(result: CommandResult): ClientResult = ClientResult.Answered(Response.Outcome.Success(result))

internal fun refused(error: AgentError): ClientResult = ClientResult.Answered(Response.Outcome.Failure(error))

internal fun answeringInfo(
    info: CommandResult.InfoResult,
    answer: (Command) -> ClientResult,
): (Command) -> ClientResult =
    { command ->
        if (command == Command.Info) answered(info) else answer(command)
    }
