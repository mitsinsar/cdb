package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.client.connection.sendOnce
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.client.discovery.isProcessAlive

internal const val CONNECT_POLL_MS = 100L
private const val NANOS_PER_MILLI = 1_000_000L

object Cdb {
    /**
     * Finds the app with the cdb agent named [app] (a name or a pid), or the only one running when [app] is null,
     * and checks that its agent answers.
     * @throws CdbException.NoApp when no app matches by [ConnectOptions.timeout], or several do.
     * @throws CdbException.Unreachable when the app's agent does not answer.
     * @throws CdbException.Refused when the agent refuses to say its version, for example `Unauthorized` when the
     * port file's token is not the agent's.
     * @throws CdbException.UnexpectedResult when the agent answers with another kind of result.
     */
    @JvmStatic
    @JvmOverloads
    fun connect(
        app: String? = null,
        options: ConnectOptions = ConnectOptions(),
    ): CdbApp = connectorFor(options).connect(app, options.timeout.toMillis())

    private fun connectorFor(options: ConnectOptions): Connector =
        Connector(
            AppDirectory(options.home, ::isProcessAlive, System.err::println),
            ::sendOnce,
            ConnectTiming(::monotonicMillis, Thread::sleep),
        )
}

private fun monotonicMillis(): Long = System.nanoTime() / NANOS_PER_MILLI
