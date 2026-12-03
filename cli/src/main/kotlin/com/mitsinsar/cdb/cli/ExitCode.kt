package com.mitsinsar.cdb.cli

import com.mitsinsar.cdb.protocol.response.AgentError

private const val NO_APP_VALUE = 3
private const val AGENT_ERROR_VALUE = 4

enum class ExitCode(
    val value: Int,
) {
    DONE(0),
    CHECK_FAILED(1),
    BAD_USAGE(2),
    NO_APP(NO_APP_VALUE),
    AGENT_ERROR(AGENT_ERROR_VALUE),
}

fun exitCodeFor(error: AgentError): ExitCode =
    when (error) {
        is AgentError.Unauthorized, is AgentError.UnsupportedVersion, is AgentError.Busy -> {
            ExitCode.NO_APP
        }

        is AgentError.BadRequest -> {
            ExitCode.BAD_USAGE
        }

        is AgentError.NotFound, is AgentError.Ambiguous, is AgentError.Timeout, is AgentError.CheckFailed,
        is AgentError.HookFailed,
        -> {
            ExitCode.CHECK_FAILED
        }

        is AgentError.Internal -> {
            ExitCode.AGENT_ERROR
        }
    }
