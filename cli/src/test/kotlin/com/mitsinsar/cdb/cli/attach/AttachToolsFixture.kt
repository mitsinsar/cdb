package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response

internal const val FAKE_OWN_PID = 1L
internal const val FAKE_USER = "me"

internal val infoAnswer: ClientResult =
    ClientResult.Answered(Response.Outcome.Success(CommandResult.InfoResult("0.1.0", windowCount = 1)))

internal fun attachToolsOf(
    jvmAttach: JvmAttach,
    clock: FakeClock,
): AttachTools =
    AttachTools(
        jvmAttach = jvmAttach,
        lookUpProcess = { ProcessLookup.Running(FAKE_USER) },
        askInfo = { _, _ -> infoAnswer },
        environment = AttachEnvironment(FAKE_OWN_PID, FAKE_USER, clock::now, clock::pause),
    )
