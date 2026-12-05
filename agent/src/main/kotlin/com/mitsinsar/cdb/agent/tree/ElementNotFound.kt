package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun elementNotFound(
    closest: List<String>,
    searchedWindows: List<WindowTree>,
): AgentError.NotFound = AgentError.NotFound(closest, MissingSubject.ELEMENT, reasonOfMiss(searchedWindows))

internal fun elementOnlyScrolledOut(
    closest: List<String>,
    scrolledOutCount: Int,
): AgentError.NotFound =
    AgentError.NotFound(closest, MissingSubject.ELEMENT, NotFoundReason.ONLY_SCROLLED_OUT, count = scrolledOutCount)

private fun reasonOfMiss(searchedWindows: List<WindowTree>): NotFoundReason? =
    NotFoundReason.IN_FILE_DIALOG.takeIf { searchedWindows.any(WindowTree::isFileDialog) }
