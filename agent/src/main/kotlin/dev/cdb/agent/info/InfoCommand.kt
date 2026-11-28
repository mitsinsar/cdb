package dev.cdb.agent.info

import dev.cdb.agent.server.CommandHandler
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.response.AgentError
import dev.cdb.protocol.response.CommandResult
import dev.cdb.protocol.response.Response.Outcome
import java.awt.EventQueue
import java.awt.Window
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

private const val EVENT_THREAD_TIMEOUT_MS = 2_000L
private const val EVENT_THREAD_TIMEOUT_MESSAGE = "The app's UI thread did not answer within $EVENT_THREAD_TIMEOUT_MS ms"

internal class InfoCommand(
    private val agentVersion: String,
) : CommandHandler {
    override fun handle(command: Command): Outcome =
        when (val windowCount = readOnEventThread(::countShowingWindows)) {
            is EventThreadRead.Read -> Outcome.Success(CommandResult.InfoResult(agentVersion, windowCount.value))
            EventThreadRead.TimedOut -> Outcome.Failure(AgentError.Timeout(EVENT_THREAD_TIMEOUT_MESSAGE))
        }

    private fun countShowingWindows(): Int = Window.getWindows().count { window -> window.isShowing }

    private fun <T> readOnEventThread(read: () -> T): EventThreadRead<T> {
        val result = CompletableFuture<EventThreadRead<T>>()
        EventQueue.invokeLater {
            runCatching(read)
                .onSuccess { value -> result.complete(EventThreadRead.Read(value)) }
                .onFailure(result::completeExceptionally)
        }
        return result.completeOnTimeout(EventThreadRead.TimedOut, EVENT_THREAD_TIMEOUT_MS, TimeUnit.MILLISECONDS).join()
    }

    private sealed interface EventThreadRead<out T> {
        data class Read<T>(
            val value: T,
        ) : EventThreadRead<T>

        data object TimedOut : EventThreadRead<Nothing>
    }
}
