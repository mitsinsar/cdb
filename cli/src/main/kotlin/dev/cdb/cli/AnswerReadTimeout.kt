package dev.cdb.cli

import dev.cdb.cli.client.REQUEST_TIMEOUT_MS
import dev.cdb.protocol.request.Command

// The agent's last check before it answers a timed-out wait can take two of its 5 s UI-thread timeouts (finding
// Compose's class loader, then reading the windows), so the answer may arrive up to 10 s after the wait's timeout.
internal const val WAIT_ANSWER_MARGIN_MS = 15_000L

internal fun readTimeoutOf(command: Command): Long {
    if (command !is Command.Wait) return REQUEST_TIMEOUT_MS
    if (command.timeoutMs > Long.MAX_VALUE - WAIT_ANSWER_MARGIN_MS) return Long.MAX_VALUE
    return command.timeoutMs + WAIT_ANSWER_MARGIN_MS
}
