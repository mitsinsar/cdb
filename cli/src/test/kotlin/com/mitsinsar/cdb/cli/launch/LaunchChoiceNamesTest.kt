package com.mitsinsar.cdb.cli.launch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LaunchChoiceNamesTest {
    @Test
    fun `names every inject choice`() {
        assertEquals(Inject.entries.toSet(), INJECT_NAMES.values.toSet())
    }

    @Test
    fun `names every until choice`() {
        assertEquals(Until.entries.toSet(), UNTIL_NAMES.values.toSet())
    }
}
