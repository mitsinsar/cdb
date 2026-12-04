package com.mitsinsar.cdb.cli.dialog

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class DialogPathsTest {
    private val workingDirectory = Path.of("/work/project")

    @Test
    fun `resolves a relative path against the working directory`() {
        assertEquals("/work/project/a b.txt", absolutePathOf("a b.txt", workingDirectory))
    }

    @Test
    fun `normalizes dot dot segments`() {
        assertEquals("/work/x/ü.txt", absolutePathOf("../x/ü.txt", workingDirectory))
    }

    @Test
    fun `keeps an absolute path`() {
        assertEquals("/abs/c.txt", absolutePathOf("/abs/c.txt", workingDirectory))
    }
}
