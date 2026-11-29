package dev.cdb.agent.wait

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ComposeRecomposersTest {
    @Test
    fun `reports no compose yet until a compose window has been seen`() {
        val read = ComposeRecomposers { null }.read()

        assertEquals(RecomposerRead.NoComposeYet, read)
    }

    @Test
    fun `reports unavailable when the compose classes found lack the recomposer`() {
        val read = ComposeRecomposers { ComposeRecomposersTest::class.java.classLoader }.read()

        assertEquals(RecomposerRead.Unavailable, read)
    }
}
