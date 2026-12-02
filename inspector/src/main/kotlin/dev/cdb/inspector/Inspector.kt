package dev.cdb.inspector

import dev.cdb.inspector.server.InspectorServer
import dev.cdb.inspector.server.PageFiles
import dev.cdb.inspector.server.PageToken
import java.io.IOException
import java.security.SecureRandom

sealed interface InspectorStart {
    class Started(
        val inspector: RunningInspector,
    ) : InspectorStart

    data class Failed(
        val reason: String,
    ) : InspectorStart
}

class RunningInspector internal constructor(
    private val server: InspectorServer,
    val port: Int,
) : AutoCloseable {
    val url: String = server.addressAt(port)

    override fun close() {
        server.stop()
    }
}

fun startInspector(setup: InspectorSetup): InspectorStart =
    try {
        val server = InspectorServer(setup, PageToken.generate(SecureRandom()), PageFiles("", "", ""))
        InspectorStart.Started(RunningInspector(server, server.start()))
    } catch (error: IOException) {
        InspectorStart.Failed(error.message ?: error.javaClass.name)
    }
