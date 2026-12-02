package dev.cdb.cli.inspect

import dev.cdb.cli.CLI_FLAG_NAMES
import dev.cdb.cli.CommandRunner
import dev.cdb.cli.RunnerSetup
import dev.cdb.cli.marks.MemoryMarkStore
import dev.cdb.client.allAliveAppDirectory
import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.FEATURE_SCREENSHOT_TREE
import dev.cdb.protocol.request.SLICE_ONE_COMMANDS
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.MissingSubject
import dev.cdb.protocol.response.Response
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
