package com.mitsinsar.cdb.cli.attach

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.mitsinsar.cdb.cli.AppCommand
import com.mitsinsar.cdb.cli.HELP_LINE_BREAK
import com.mitsinsar.cdb.client.discovery.AppDirectory
import com.mitsinsar.cdb.protocol.json.toJsonText
import java.nio.file.Path

internal data class AttachCommandSetup(
    val bundledAgent: Path?,
    val isStderrTerminal: Boolean,
)

internal class AttachCommand(
    directory: AppDirectory,
    private val tools: AttachTools,
    private val setup: AttachCommandSetup,
) : AppCommand(name = "attach", appHelp = AttachText.APP_OPTION_HELP) {
    private val app by argument(help = AttachText.APP_HELP).optional()
    private val flags by AttachFlags()
    private val attacher = Attacher(directory, tools, ::reportTarget)
    private val cdbHome = directory.home

    override fun help(context: Context): String = AttachText.HELP

    override fun helpEpilog(context: Context): String =
        listOf(AttachText.EXAMPLE, AttachText.DYNAMIC_AGENT_NOTE).joinToString(HELP_LINE_BREAK)

    override fun run() {
        val spec = specOrUsageError(queryOrUsageError())
        when (val result = attacher.attach(spec)) {
            is AttachResult.Attached -> echo(render(result))
            is AttachResult.AlreadyAttached -> echo(render(result))
            is AttachResult.Failed -> exitWith(result.failure)
        }
    }

    private fun queryOrUsageError(): String {
        val given = app
        val option = options.app
        if (given != null && option != null) throw usageError(AttachText.BOTH_APP_FORMS)
        return given ?: option ?: throw usageError(AttachTargetText.noApp(attachableLabels()))
    }

    private fun specOrUsageError(query: String): AttachSpec =
        when (val choice = chooseAttachSpec(flags.requested(query), setup.bundledAgent, cdbHome)) {
            is AttachSpecChoice.Built -> choice.spec
            is AttachSpecChoice.Invalid -> throw usageError(choice.problem)
        }

    private fun attachableLabels(): List<String> =
        jvmLabelsOf(jvmsOrEmpty(tools.jvmAttach.listJvms()).filter { jvm -> jvm.pid != tools.environment.ownPid })

    private fun render(result: AttachResult.Attached): String {
        if (options.json) return AttachPrinter.json(result.portFile, isAlreadyAttached = false).toJsonText()
        return AttachPrinter.text(result)
    }

    private fun render(result: AttachResult.AlreadyAttached): String {
        if (options.json) return AttachPrinter.json(result.portFile, isAlreadyAttached = true).toJsonText()
        return AttachPrinter.text(result)
    }

    private fun reportTarget(label: String) {
        if (setup.isStderrTerminal) echo(AttachText.attaching(label), err = true)
    }

    private fun usageError(problem: String): UsageError = UsageError(problem).apply { context = currentContext }
}
