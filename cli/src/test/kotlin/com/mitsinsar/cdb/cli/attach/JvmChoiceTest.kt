package com.mitsinsar.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val OWN_PID = 1L

class JvmChoiceTest {
    private val notes = attachableJvmOf(pid = 30, displayName = "com.example.Notes")
    private val mail = attachableJvmOf(pid = 20, displayName = "com.example.Mail")
    private val otherMail = attachableJvmOf(pid = 10, displayName = "com.example.Mail")

    @Test
    fun `chooses a listed JVM by pid`() {
        val choice = chooseJvm(listOf(notes), query = "30", ownPid = OWN_PID)

        assertEquals(JvmChoice.Chosen(30), choice)
    }

    @Test
    fun `reports a pid that no listed JVM has with the attachable ones`() {
        val choice = chooseJvm(listOf(notes, mail), query = "999", ownPid = OWN_PID)

        assertEquals(JvmChoice.Unlisted(999, listOf(mail, notes)), choice)
    }

    @Test
    fun `chooses the only JVM with the name`() {
        val choice = chooseJvm(listOf(notes, mail), query = "Notes", ownPid = OWN_PID)

        assertEquals(JvmChoice.Chosen(30), choice)
    }

    @Test
    fun `lists every other JVM when no name matches`() {
        val choice = chooseJvm(listOf(notes, mail), query = "Setings", ownPid = OWN_PID)

        assertEquals(JvmChoice.NoMatch("Setings", listOf(mail, notes)), choice)
    }

    @Test
    fun `lists the matching JVMs when several have the name`() {
        val choice = chooseJvm(listOf(notes, mail, otherMail), query = "Mail", ownPid = OWN_PID)

        assertEquals(JvmChoice.Several("Mail", listOf(otherMail, mail)), choice)
    }

    @Test
    fun `never chooses its own process`() {
        val own = attachableJvmOf(pid = OWN_PID, displayName = "com.example.Cdb")

        val choice = chooseJvm(listOf(own, notes), query = "Cdb", ownPid = OWN_PID)

        assertEquals(JvmChoice.NoMatch("Cdb", listOf(notes)), choice)
    }
}
