package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.protocol.ProtocolVersion
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.Request
import com.mitsinsar.cdb.protocol.request.RequestCodec
import java.net.InetAddress
import java.net.Socket
import java.nio.charset.StandardCharsets

private const val REQUEST_ID = 1L
private const val DISCONNECT_AFTER_MS = 200L
private const val RELEASE_SETTLE_MS = 500L

fun sendThenDisconnect(
    app: SampleAppProcess,
    command: Command,
) {
    val request = Request(REQUEST_ID, app.portFile.token, ProtocolVersion.CURRENT, command)
    val line = (RequestCodec.encode(request) + "\n").toByteArray(StandardCharsets.UTF_8)
    Socket(InetAddress.getLoopbackAddress(), app.portFile.port).use { socket ->
        socket.getOutputStream().write(line)
        Thread.sleep(DISCONNECT_AFTER_MS)
    }
    // The agent checks for a disconnect only now and then while it holds, so a tap sent at once would race the release.
    Thread.sleep(RELEASE_SETTLE_MS)
}
