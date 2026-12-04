package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.cli.TargetWaitText
import com.mitsinsar.cdb.mcp.tools.cdb.ParameterName
import com.mitsinsar.cdb.protocol.request.DEFAULT_TARGET_WAIT_MS
import com.mitsinsar.cdb.protocol.request.TARGET_WAIT_MAX_MS

private val targetWaitHelp =
    TargetWaitText.parameterHelp(DEFAULT_TARGET_WAIT_MS, TARGET_WAIT_MAX_MS, McpToolText.MILLISECONDS)

internal val targetWaitParameters = mapOf(ParameterName.WAIT_MS to targetWaitHelp)

internal fun optionalTargetWaitParameters(
    text: String,
    tag: String,
    mark: String,
): Map<String, String> =
    mapOf(ParameterName.WAIT_MS to "$targetWaitHelp ${TargetWaitText.needsTargetHelp(text, tag, mark)}")
