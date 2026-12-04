package com.mitsinsar.cdb.agent.menu

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val MAC_OS_NAME = "Mac OS X"
private const val LINUX_OS_NAME = "Linux"

class ScreenMenuBarTest {
    @Test
    fun `treats a menu bar that is not showing as the screen menu bar`() {
        val isScreen = isScreenMenuBar(menuBarShowingInWindow = false, useScreenMenuBarProperty = null, LINUX_OS_NAME)

        assertTrue(isScreen)
    }

    @Test
    fun `treats the property as the screen menu bar only on macOS`() {
        val isScreenOnMac = isScreenMenuBar(menuBarShowingInWindow = true, "true", MAC_OS_NAME)
        val isScreenOnLinux = isScreenMenuBar(menuBarShowingInWindow = true, "true", LINUX_OS_NAME)

        assertTrue(isScreenOnMac)
        assertFalse(isScreenOnLinux)
    }

    @Test
    fun `keeps a showing menu bar in its window without the property`() {
        val isScreen = isScreenMenuBar(menuBarShowingInWindow = true, useScreenMenuBarProperty = null, MAC_OS_NAME)

        assertFalse(isScreen)
    }
}
