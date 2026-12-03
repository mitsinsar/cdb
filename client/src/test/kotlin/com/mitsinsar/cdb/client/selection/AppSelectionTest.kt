package com.mitsinsar.cdb.client.selection

import com.mitsinsar.cdb.client.samplePortFile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppSelectionTest {
    private val notes = samplePortFile(pid = 101, name = "Notes")
    private val mail = samplePortFile(pid = 202, name = "Mail")

    @Test
    fun `selects the only running app when no query is given`() {
        val selection = selectApp(listOf(notes), query = null)

        assertEquals(AppSelection.Selected(notes), selection)
    }

    @Test
    fun `selects by pid`() {
        val selection = selectApp(listOf(notes, mail), query = "202")

        assertEquals(AppSelection.Selected(mail), selection)
    }

    @Test
    fun `selects by name`() {
        val selection = selectApp(listOf(notes, mail), query = "Notes")

        assertEquals(AppSelection.Selected(notes), selection)
    }

    @Test
    fun `reports several running when no query is given`() {
        val selection = selectApp(listOf(notes, mail), query = null)

        assertEquals(AppSelection.SeveralRunning(listOf(notes, mail)), selection)
    }

    @Test
    fun `reports none running when no app is running`() {
        val selection = selectApp(emptyList(), query = null)

        assertEquals(AppSelection.NoneRunning, selection)
    }

    @Test
    fun `reports no match with the running apps when the query matches none`() {
        val selection = selectApp(listOf(notes, mail), query = "Calendar")

        assertEquals(AppSelection.NoMatch("Calendar", listOf(notes, mail)), selection)
    }

    @Test
    fun `reports several running when two apps share the queried name`() {
        val secondNotes = samplePortFile(pid = 303, name = "Notes")

        val selection = selectApp(listOf(notes, secondNotes), query = "Notes")

        assertEquals(AppSelection.SeveralRunning(listOf(notes, secondNotes)), selection)
    }
}
