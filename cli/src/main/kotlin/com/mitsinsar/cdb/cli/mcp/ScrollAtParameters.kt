package com.mitsinsar.cdb.cli.mcp

import com.mitsinsar.cdb.mcp.tools.cdb.ScrollRequest

internal fun otherScrollTargetParameters(request: ScrollRequest): List<String> =
    listOfNotNull(
        givenContainerParameter(request),
        givenToParameter(request),
        SCROLL_PARAMETERS.until.text.takeIf { request.until != null },
        SCROLL_PARAMETERS.until.tag.takeIf { request.untilTag != null },
    )

private fun givenToParameter(request: ScrollRequest): String? {
    val names = SCROLL_TO_PARAMETERS
    return listOfNotNull(
        names.selector.text.takeIf { request.to != null },
        names.selector.tag.takeIf { request.toTag != null },
        names.selector.index.takeIf { request.toIndex != null },
        names.mark.takeIf { request.toMark != null },
    ).firstOrNull()
}
