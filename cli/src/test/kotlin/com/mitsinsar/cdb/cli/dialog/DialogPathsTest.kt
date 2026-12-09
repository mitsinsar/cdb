package com.mitsinsar.cdb.cli.dialog

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class DialogPathsTest {
    private val workingDirectory = Path.of("/work/project")

    @Test
    fun `resolves a relative path against the working directory`() {
        assertEquals(Path.of("/work/project/a b.txt").toString(), absolutePathOf("a b.txt", workingDirectory))
    }

    @Test
    fun `normalizes dot dot segments`() {
        assertEquals(Path.of("/work/x/ü.txt").toString(), absolutePathOf("../x/ü.txt", workingDirectory))
    }

    @Test
    fun `keeps an absolute path`() {
        assertEquals(Path.of("/abs/c.txt").toString(), absolutePathOf("/abs/c.txt", workingDirectory))
    }
}
