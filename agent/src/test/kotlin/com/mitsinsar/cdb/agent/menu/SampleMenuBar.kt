package com.mitsinsar.cdb.agent.menu

import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JCheckBoxMenuItem
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.JRadioButtonMenuItem
import javax.swing.KeyStroke

internal class SampleMenuBar {
    var workCount = 0
        private set
    val darkMode = JCheckBoxMenuItem("Dark mode", true)
    val menuBar = JMenuBar()

    init {
        val view = JMenu("View")
        view.add(workItem())
        view.addSeparator()
        view.add(darkMode)
        view.add(JRadioButtonMenuItem("Compact", false))
        view.add(JMenuItem("Export…").apply { isEnabled = false })
        menuBar.add(view)
        menuBar.add(JMenu("Help"))
    }

    private fun workItem(): JMenuItem {
        val work = JMenuItem("Work")
        work.accelerator = KeyStroke.getKeyStroke(KeyEvent.VK_3, InputEvent.META_DOWN_MASK)
        work.addActionListener { workCount += 1 }
        return work
    }
}
