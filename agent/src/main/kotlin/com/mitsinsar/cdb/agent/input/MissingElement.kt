package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.agent.tree.WindowRead
import com.mitsinsar.cdb.agent.tree.closestIn
import com.mitsinsar.cdb.agent.tree.elementNotFound
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.response.AgentError

internal fun missingElementError(
    windowRead: WindowRead.Windows,
    target: TapTarget,
): AgentError {
    if (!windowRead.isComplete) return AgentError.Timeout(PARTIAL_TREE_MESSAGE)
    return elementNotFound(closestIn(windowRead.windows, target), windowRead.windows)
}
