package dev.cdb.agent.input

import dev.cdb.agent.edt.toOutcome
import dev.cdb.agent.server.ClientLink
import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.Response.Outcome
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
        val point = edtTargetPointer.pointAtContainer(scrollUntil.container, scrollUntil.window)
        return point.toOutcome(timeoutMessage) { containerPoint ->
            answerAfterPointing(containerPoint, timeoutMessage) { pointed ->
                scrollUntilLoop.scroll(ScrollRun(scrollUntil, pointed.pointer, client, deadlineNanos))
            }
        }
    }
}
