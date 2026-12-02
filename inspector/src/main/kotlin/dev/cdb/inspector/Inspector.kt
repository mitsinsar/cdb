package dev.cdb.inspector

import dev.cdb.inspector.server.InspectorServer
import dev.cdb.inspector.server.PageFiles
import dev.cdb.inspector.server.PageLoad
import dev.cdb.inspector.server.PageResources
import dev.cdb.inspector.server.PageToken
import dev.cdb.inspector.server.ServerText
import java.io.IOException
import java.security.SecureRandom

sealed interface InspectorStart {
    class Started(
        val inspector: InspectorHandle,
    ) : InspectorStart

    data class Failed(
        val reason: String,
    ) : InspectorStart
}

class RunningInspector internal constructor(
    private val server: InspectorServer,
    override val port: Int,
) : InspectorHandle {
    override val url: String = server.addressAt(port)

    override fun close() {
        server.stop()
    }
}

fun startInspector(setup: InspectorSetup): InspectorStart =
    when (val page = PageResources.load(PageResources::class.java.classLoader)) {
        is PageLoad.Missing -> InspectorStart.Failed(ServerText.missingPage(page.file))
        is PageLoad.Loaded -> startedOnLoopback(setup, page.files)
    }

private fun startedOnLoopback(
    setup: InspectorSetup,
    page: PageFiles,
): InspectorStart =
    try {
        val server = InspectorServer(setup, PageToken.generate(SecureRandom()), page)
        InspectorStart.Started(RunningInspector(server, server.start()))
    } catch (error: IOException) {
        InspectorStart.Failed(error.message ?: error.javaClass.name)
    }
