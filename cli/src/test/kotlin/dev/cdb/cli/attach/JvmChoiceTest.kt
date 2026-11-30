package dev.cdb.cli.attach

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val OWN_PID = 1L

class JvmChoiceTest {
    private val notes = AttachableJvm(pid = 30, name = "Notes")
    private val mail = AttachableJvm(pid = 20, name = "Mail")
    private val otherMail = AttachableJvm(pid = 10, name = "Mail")

    @Test
    fun `chooses a JVM by pid even when it is not listed`() {
        val choice = chooseJvm(listOf(notes), query = "999", ownPid = OWN_PID)

        assertEquals(JvmChoice.Chosen(999), choice)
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
        val own = AttachableJvm(pid = OWN_PID, name = "Cdb")

        val choice = chooseJvm(listOf(own, notes), query = "Cdb", ownPid = OWN_PID)

        assertEquals(JvmChoice.NoMatch("Cdb", listOf(notes)), choice)
    }
}
