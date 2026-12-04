package com.mitsinsar.cdb.agent.menu

import java.awt.AWTEvent
import java.awt.event.InvocationEvent
import javax.swing.JMenuItem

// Posted rather than clicked in the current step: an item that opens a modal dialog would hold the step, and so the
// command, until that dialog closed.
internal fun postMenuClick(
    post: (AWTEvent) -> Unit,
    item: JMenuItem,
) = post(InvocationEvent(item) { item.doClick(0) })
