package com.mitsinsar.cdb.agent.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PopupTriggerTest {
    @Test
    fun `fires the popup trigger on release on windows`() {
        val trigger = popupTriggerOf("Windows 11")

        assertEquals(PopupTrigger.ON_RELEASE, trigger)
    }

    @Test
    fun `fires the popup trigger on press on macos and linux`() {
        val triggers = listOf("Mac OS X", "Linux").map(::popupTriggerOf)

        assertEquals(listOf(PopupTrigger.ON_PRESS, PopupTrigger.ON_PRESS), triggers)
    }
}
