package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.edt.toOutcome
import com.mitsinsar.cdb.agent.server.ClientLink
import com.mitsinsar.cdb.agent.server.CommandHandler
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.NO_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import java.util.concurrent.TimeUnit

internal class ScrollUntilCommand(
    private val edtTargetPointer: EdtTargetPointer,
    private val scrollUntilLoop: ScrollUntilLoop,
    private val nanoTime: () -> Long,
) : CommandHandler {
    override fun handle(
        command: Command,
        client: ClientLink,
    ): Outcome {
        val scrollUntil = command as Command.ScrollUntil
        val check = checkScrollUntil(scrollUntil)
        if (check is ScrollUntilCheck.Refused) return Outcome.Failure(AgentError.BadRequest(check.message))
        val deadlineNanos = nanoTime() + TimeUnit.MILLISECONDS.toNanos(scrollUntil.timeoutMs)
        val timeoutMessage = edtTargetPointer.timeoutMessage
        val point =
            edtTargetPointer.pointAtContainer(
                scrollUntil.container,
                scrollUntil.window,
                TargetWaitRequest(NO_TARGET_WAIT_MS, client),
            )
        return point.toOutcome(timeoutMessage) { containerPoint ->
            answerAfterPointing(containerPoint, timeoutMessage) { pointed ->
                scrollUntilLoop.scroll(ScrollRun(scrollUntil, scrolledPaneOf(pointed), client, deadlineNanos))
            }
        }
    }
}
