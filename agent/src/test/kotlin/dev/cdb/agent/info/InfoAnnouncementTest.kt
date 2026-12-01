package dev.cdb.agent.info

import dev.cdb.protocol.request.FEATURE_CLEAR_FIELD
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InfoAnnouncementTest {
    @Test
    fun `announces the clear field feature`() {
        val announcement = InfoAnnouncement(agentVersion = "1.0", commands = emptyList())

        assertTrue(FEATURE_CLEAR_FIELD in announcement.features, "Features: ${announcement.features}")
    }
}
