package com.mitsinsar.cdb.agent.input

import java.awt.Window

internal fun interface ShowingWindows {
    fun showingWindow(index: Int): Window?
}
