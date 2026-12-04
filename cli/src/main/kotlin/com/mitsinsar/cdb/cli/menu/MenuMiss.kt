package com.mitsinsar.cdb.cli.menu

import com.mitsinsar.cdb.cli.NotFoundRefusal
import com.mitsinsar.cdb.cli.closestSuffix
import com.mitsinsar.cdb.cli.labelOf
import com.mitsinsar.cdb.protocol.request.Command

internal fun describeMissingMenu(refusal: NotFoundRefusal): String {
    val closest = refusal.error.closest
    val path = (refusal.command as? Command.InvokeMenu)?.path
    if (closest.isEmpty() || path == null) return MenuText.noMenuBar(labelOf(refusal.app))
    return MenuText.noMenuEntry(path, labelOf(refusal.app)) + closestSuffix(closest)
}
