package com.mitsinsar.cdb.agent.window

import java.awt.Window
import javax.swing.JMenuBar
import javax.swing.RootPaneContainer

internal fun menuBarOf(window: Window): JMenuBar? = (window as? RootPaneContainer)?.rootPane?.jMenuBar
