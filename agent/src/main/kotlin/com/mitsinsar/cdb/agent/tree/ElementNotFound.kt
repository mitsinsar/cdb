package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.response.AgentError
import com.mitsinsar.cdb.protocol.response.MissingSubject
import com.mitsinsar.cdb.protocol.response.NotFoundReason
import com.mitsinsar.cdb.protocol.tree.WindowTree

internal fun elementNotFound(
    closest: List<String>,
    searchedWindows: List<WindowTree>,
): AgentError.NotFound = AgentError.NotFound(closest, MissingSubject.ELEMENT, reasonOfMiss(searchedWindows))

private fun reasonOfMiss(searchedWindows: List<WindowTree>): NotFoundReason? =
    NotFoundReason.IN_FILE_DIALOG.takeIf {
        searchedWindows.isNotEmpty() && searchedWindows.all(WindowTree::isFileDialog)
    }
