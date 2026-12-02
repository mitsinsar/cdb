package dev.cdb.cli.attach

import dev.cdb.cli.AgentErrorText
import dev.cdb.cli.DurationText
import dev.cdb.cli.ExitCode
import dev.cdb.cli.selection.appsUnreadable
import dev.cdb.client.discovery.AppDirectory
import dev.cdb.client.discovery.RunningApps
import dev.cdb.client.discovery.readRunningApps
import dev.cdb.protocol.discovery.PortFile
import dev.cdb.protocol.discovery.PortFileLocation
import dev.cdb.protocol.response.AgentError

internal class AgentLoading(
    private val directory: AppDirectory,
    private val tools: AttachTools,
) {
    fun loadAndConfirm(run: AttachRun): AttachResult {
        val spec = run.spec
        val load = AgentLoad(run.target.pid, spec.agentJar, spec.options, agentJarRelease(spec.agentJar))
        val remainingMs = run.deadlineMs - tools.environment.clock()
        return when (val loaded = runWithin(remainingMs) { tools.jvmAttach.loadAgent(load) }) {
            is Bounded.Finished -> confirmLoad(loaded.value, run)
            Bounded.TimedOut -> timedOut(AttachOutcomeText.attachNotFinished(run.target.label, timeoutText(run)))
        }
    }

    private fun confirmLoad(
        outcome: LoadOutcome,
        run: AttachRun,
    ): AttachResult {
        val failure = loadFailureOf(outcome, run.target.label)
        if (failure != null) return AttachResult.Failed(failure)
        return when (val running = readRunningApps(directory)) {
            is RunningApps.Unreadable -> AttachResult.Failed(appsUnreadable(running))
            is RunningApps.Listed -> confirmPortFile(running.apps, run)
        }
    }

    private fun confirmPortFile(
        apps: List<PortFile>,
        run: AttachRun,
    ): AttachResult {
        if (apps.none { app -> app.pid == run.target.pid }) {
            return failedWith(ExitCode.NO_APP, noPortFileMessage(run.target))
        }
        return answerResult(AgentAnswerWait(directory, tools).await(run.target.pid, run.deadlineMs), run)
    }

    private fun answerResult(
        answer: AgentAnswer,
        run: AttachRun,
    ): AttachResult =
        when (answer) {
            is AgentAnswer.Answered -> AttachResult.Attached(answer.portFile)
            is AgentAnswer.Errored -> agentFailed(run.target.label, answer.error)
            is AgentAnswer.AppsUnreadable -> AttachResult.Failed(appsUnreadable(answer.running))
            AgentAnswer.TimedOut -> timedOut(AttachOutcomeText.agentSilentInTime(run.target.label, timeoutText(run)))
        }

    private fun noPortFileMessage(target: AttachTarget): String =
        AttachOutcomeText.noPortFile(target.label, PortFileLocation.appsDirectory(directory.home))
}

private fun agentFailed(
    appLabel: String,
    error: AgentError.Internal,
): AttachResult.Failed = failedWith(ExitCode.AGENT_ERROR, AgentErrorText.agentFailed(appLabel, error.message))

private fun timeoutText(run: AttachRun): String = DurationText.of(run.spec.timeoutMs)
