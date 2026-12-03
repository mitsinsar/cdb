package com.mitsinsar.cdb.cli.screenshot.windows

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class WindowFileNamesTest {
    @Test
    fun `adds the index before the extension`() {
        assertEquals(Path.of("out", "shot-1.png"), windowFileOf(Path.of("out", "shot.png"), index = 1))
    }

    @Test
    fun `adds png when there is no extension`() {
        assertEquals(Path.of("shot-0.png"), windowFileOf(Path.of("shot"), index = 0))
    }

    @Test
    fun `keeps dots in the folder name`() {
        assertEquals(Path.of("v1.2", "shot-3.png"), windowFileOf(Path.of("v1.2", "shot"), index = 3))
    }
}
