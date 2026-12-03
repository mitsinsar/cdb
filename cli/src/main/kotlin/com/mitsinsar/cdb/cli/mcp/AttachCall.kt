package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.attach.AttachPrinter
import com.mitsinsar.cdb.cli.attach.AttachResult
import com.mitsinsar.cdb.cli.attach.AttachSpecChoice
import com.mitsinsar.cdb.cli.attach.Attacher
import com.mitsinsar.cdb.cli.attach.DEFAULT_ATTACH_TIMEOUT_MS
import com.mitsinsar.cdb.cli.attach.RequestedAttach
import com.mitsinsar.cdb.cli.attach.chooseAttachSpec
import com.mitsinsar.cdb.mcp.tools.cdb.AttachRequest
import com.mitsinsar.cdb.mcp.tools.cdb.ToolAnswer
import java.nio.file.Path

internal class AttachCall(
    private val attacher: Attacher,
    private val bundledAgent: Path?,
    private val cdbHome: Path,
) {
    fun attach(request: AttachRequest): ToolAnswer {
        val timeoutMs = request.timeoutMs ?: DEFAULT_ATTACH_TIMEOUT_MS
        val requested = RequestedAttach(request.app, request.name, agent = null, timeoutMs = timeoutMs)
        return when (val choice = chooseAttachSpec(requested, bundledAgent, cdbHome)) {
            is AttachSpecChoice.Built -> answerOf(attacher.attach(choice.spec))
            is AttachSpecChoice.Invalid -> ToolAnswer.InvalidArguments(choice.problem)
        }
    }
}

private fun answerOf(result: AttachResult): ToolAnswer =
    when (result) {
        is AttachResult.Attached -> {
            succeeded(AttachPrinter.text(result), AttachPrinter.json(result.portFile, isAlreadyAttached = false))
        }

        is AttachResult.AlreadyAttached -> {
            succeeded(AttachPrinter.text(result), AttachPrinter.json(result.portFile, isAlreadyAttached = true))
        }

        is AttachResult.Failed -> {
            failedWith(result.failure)
        }
    }
