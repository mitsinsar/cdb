package com.mitsinsar.cdb.agent.wait

import com.mitsinsar.cdb.agent.tree.indexOf
import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.tree.UiNode

internal fun pickMatch(
    matches: List<UiNode>,
    target: TapTarget,
): UiNode? = matches.getOrNull(indexOf(target) ?: 0)
