package dev.cdb.cli.attach

import dev.cdb.client.connection.ClientResult
import dev.cdb.protocol.discovery.PortFile

private const val USER_NAME_PROPERTY = "user.name"

internal fun systemAttachTools(
    askInfo: (PortFile, Long) -> ClientResult,
    clock: () -> Long,
): AttachTools =
    AttachTools(
        jvmAttach = jvmAttachForThisRuntime(),
        lookUpProcess = ::lookUpProcess,
        askInfo = askInfo,
        environment =
            AttachEnvironment(
                ownPid = ProcessHandle.current().pid(),
                user = System.getProperty(USER_NAME_PROPERTY).orEmpty(),
                clock = clock,
                pause = Thread::sleep,
            ),
    )

private fun lookUpProcess(pid: Long): ProcessLookup {
    val handle = ProcessHandle.of(pid).orElse(null)
    if (handle == null || !handle.isAlive) return ProcessLookup.NotRunning
    return ProcessLookup.Running(handle.info().user().orElse(null))
}
