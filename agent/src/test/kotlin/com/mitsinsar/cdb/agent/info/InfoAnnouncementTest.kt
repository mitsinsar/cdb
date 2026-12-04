package com.mitsinsar.cdb.agent.info

import com.mitsinsar.cdb.protocol.request.FEATURE_CLEAR_FIELD
import com.mitsinsar.cdb.protocol.request.FEATURE_DRAG_VIA
import com.mitsinsar.cdb.protocol.request.FEATURE_TARGET_WAIT
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InfoAnnouncementTest {
    @Test
    fun `announces the clear field feature`() {
        val announcement = InfoAnnouncement(agentVersion = "1.0", commands = emptyList())

        assertTrue(FEATURE_CLEAR_FIELD in announcement.features, "Features: ${announcement.features}")
    }

    @Test
    fun `lists drag via among its features`() {
        val announcement = InfoAnnouncement(agentVersion = "1.0", commands = emptyList())

        assertTrue(FEATURE_DRAG_VIA in announcement.features, "Features: ${announcement.features}")
    }

    @Test
    fun `announces target wait`() {
        val announcement = InfoAnnouncement(agentVersion = "1.0", commands = emptyList())

        assertTrue(FEATURE_TARGET_WAIT in announcement.features, "Features: ${announcement.features}")
    }
}
