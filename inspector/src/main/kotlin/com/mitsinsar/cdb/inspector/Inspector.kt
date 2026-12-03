package com.mitsinsar.cdb.inspector

import com.mitsinsar.cdb.inspector.server.InspectorServer
import com.mitsinsar.cdb.inspector.server.PageFiles
import com.mitsinsar.cdb.inspector.server.PageLoad
import com.mitsinsar.cdb.inspector.server.PageResources
import com.mitsinsar.cdb.inspector.server.PageToken
import com.mitsinsar.cdb.inspector.server.ServerText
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
