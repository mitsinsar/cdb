package com.mitsinsar.cdb.agent

import java.awt.AWTEvent
import java.awt.Toolkit

internal fun postToEventQueue(event: AWTEvent) = Toolkit.getDefaultToolkit().systemEventQueue.postEvent(event)
