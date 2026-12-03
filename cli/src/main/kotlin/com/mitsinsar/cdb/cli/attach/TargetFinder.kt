package com.mitsinsar.cdb.cli.attach

import com.mitsinsar.cdb.cli.CliText
import com.mitsinsar.cdb.cli.CommandFailure
import com.mitsinsar.cdb.cli.ExitCode
import com.mitsinsar.cdb.client.selection.AppSelection
import com.mitsinsar.cdb.client.selection.selectApp
import com.mitsinsar.cdb.protocol.discovery.PortFile
import com.mitsinsar.cdb.protocol.discovery.appNameOf

internal sealed interface TargetSearch {
    data class Found(
        val target: AttachTarget,
    ) : TargetSearch

    data class Unlisted(
        val target: AttachTarget,
        val attachableLabels: List<String>,
    ) : TargetSearch

    data class Missing(
        val failure: CommandFailure,
    ) : TargetSearch
}

internal class TargetFinder(
    private val tools: AttachTools,
) {
    fun find(
        query: String,
        running: List<PortFile>,
    ): TargetSearch {
        val withAgent = (selectApp(running, query) as? AppSelection.Selected)?.app
        if (withAgent != null) return TargetSearch.Found(targetOf(withAgent.pid, withAgent.name, running))
        return findAmongJvms(query, running)
    }

    private fun findAmongJvms(
        query: String,
        running: List<PortFile>,
    ): TargetSearch {
        val jvms =
            when (val listing = tools.jvmAttach.listJvms()) {
                is JvmListing.Listed -> listing.jvms
                JvmListing.AttachUnavailable -> return TargetSearch.Missing(noJdkAttachFailure())
            }
        return when (val choice = chooseJvm(jvms, query, tools.environment.ownPid)) {
            is JvmChoice.Chosen -> TargetSearch.Found(targetOf(choice.pid, nameOfJvm(jvms, choice.pid), running))
            is JvmChoice.Unlisted -> unlisted(targetOf(choice.pid, appNameOf(null), running), choice.attachable)
            is JvmChoice.NoMatch -> missing(AttachTargetText.noMatch(query, jvmLabelsOf(choice.attachable)))
            is JvmChoice.Several -> missing(AttachTargetText.several(query, jvmLabelsOf(choice.matching)))
        }
    }
}

private fun targetOf(
    pid: Long,
    name: String,
    running: List<PortFile>,
): AttachTarget = AttachTarget(pid, CliText.appLabel(name, pid), running.firstOrNull { app -> app.pid == pid })

private fun unlisted(
    target: AttachTarget,
    attachable: List<AttachableJvm>,
): TargetSearch.Unlisted = TargetSearch.Unlisted(target, jvmLabelsOf(attachable))

private fun missing(message: String): TargetSearch.Missing =
    TargetSearch.Missing(CommandFailure(ExitCode.NO_APP, message))

private fun nameOfJvm(
    jvms: List<AttachableJvm>,
    pid: Long,
): String = jvms.firstOrNull { jvm -> jvm.pid == pid }?.name ?: appNameOf(null)
