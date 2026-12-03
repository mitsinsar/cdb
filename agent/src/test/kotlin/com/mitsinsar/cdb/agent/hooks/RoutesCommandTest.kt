package com.mitsinsar.cdb.agent.hooks

import com.mitsinsar.cdb.agent.wait.ComposeLoaderSearch
import com.mitsinsar.cdb.hooks.CdbHooks
import com.mitsinsar.cdb.hooks.Registration
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.Response.Outcome
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RoutesCommandTest {
    private val registrations = mutableListOf<Registration>()

    @AfterEach
    fun closeRegistrations() {
        registrations.forEach(Registration::close)
    }

    @Test
    fun `lists routes and whether links are handled`() {
        registrations.add(CdbHooks.route("dialog") { })
        registrations.add(CdbHooks.route("settings") { })
        registrations.add(CdbHooks.links { })

        val outcome = RoutesCommand(lookupInTestLoader()).handle(Command.ListRoutes, connectedClient)

        val routes = CommandResult.Routes(listOf("dialog", "settings"), handlesLinks = true, hasHooks = true)
        assertEquals(Outcome.Success(routes), outcome)
    }

    @Test
    fun `answers no hooks when cdb-hooks is absent`() {
        val lookup = lookupWithoutHooks(ComposeLoaderSearch.NotSeen)

        val outcome = RoutesCommand(lookup).handle(Command.ListRoutes, connectedClient)

        val routes = CommandResult.Routes(emptyList(), handlesLinks = false, hasHooks = false)
        assertEquals(Outcome.Success(routes), outcome)
    }
}
